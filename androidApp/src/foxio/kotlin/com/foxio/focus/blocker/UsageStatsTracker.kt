/**
 *     Goodtime Productivity
 *     Copyright (C) Adrian Cotfas
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.foxio.focus.blocker

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.apps.adrcotfas.goodtime.blocker.TimeInterval
import com.apps.adrcotfas.goodtime.blocker.UsageOverlapCalculator
import com.apps.adrcotfas.goodtime.data.foxio.DailyAppUsageEntity
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import com.apps.adrcotfas.goodtime.platform.AppScreenTimeInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object UsageStatsTracker {
    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName,
                )
            }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun queryForegroundPackage(
        context: Context,
        lookbackMs: Long = 120_000L,
    ): String? {
        if (!hasUsageAccess(context)) return null
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val now = System.currentTimeMillis()
        val events = usm.queryEvents(now - lookbackMs, now) ?: return null
        val event = UsageEvents.Event()
        var latestPkg: String? = null
        var latestTs = 0L
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val isResume =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    @Suppress("DEPRECATION")
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
            if (isResume && event.timeStamp >= latestTs) {
                latestTs = event.timeStamp
                latestPkg = event.packageName
            }
        }
        return latestPkg
    }

    suspend fun syncTodayUsage(
        context: Context,
        settingsRepository: SettingsRepository,
        foxioRepository: FoxioRepository,
        focusIntervals: List<TimeInterval> = emptyList(),
    ) = withContext(Dispatchers.IO) {
        if (!hasUsageAccess(context)) return@withContext
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@withContext
        val cal =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        val startOfDay = cal.timeInMillis
        val now = System.currentTimeMillis()
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startOfDay, now).orEmpty()
        val settings = settingsRepository.settings.first().foxioBlocker
        val youtubeIntervals =
            if (settings.youtubeStudyFilterEnabled && focusIntervals.isNotEmpty()) {
                queryPackageIntervals(usm, YOUTUBE_PKG, startOfDay, now)
            } else {
                emptyList()
            }
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(now))
        val existingByPkg =
            foxioRepository.observeUsageSince(dateIso).first()
                .filter { it.dateIso == dateIso }
                .associateBy { it.packageName }
        val pm = context.packageManager

        stats
            .asSequence()
            .filter { it.packageName in settings.distractingPackages && it.lastTimeUsed >= startOfDay }
            .groupBy { it.packageName }
            .forEach { (pkg, pkgStats) ->
                val rawFgMs = pkgStats.maxOfOrNull { it.totalTimeInForeground } ?: 0L
                val adjustedFgMs =
                    if (pkg == YOUTUBE_PKG) {
                        UsageOverlapCalculator.wastedMsExcludingFocus(
                            appForegroundMsFromStats = rawFgMs,
                            appIntervals = youtubeIntervals,
                            focusIntervals = focusIntervals,
                            excludeFocusOverlap = settings.youtubeStudyFilterEnabled,
                        )
                    } else {
                        rawFgMs
                    }
                val minutes = (adjustedFgMs / 60_000L).toInt()
                val prevBlocked = existingByPkg[pkg]?.blockedCount ?: 0
                if (minutes <= 0 && prevBlocked == 0) return@forEach
                val label =
                    runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrElse { pkg }
                foxioRepository.upsertDailyUsage(
                    DailyAppUsageEntity(
                        dateIso = dateIso,
                        packageName = pkg,
                        appName = label,
                        wastedMinutes = minutes,
                        blockedCount = prevBlocked,
                    ),
                )
            }
    }

    @Suppress("DEPRECATION")
    private fun queryPackageIntervals(
        usm: UsageStatsManager,
        targetPkg: String,
        startMs: Long,
        endMs: Long,
    ): List<TimeInterval> {
        val events = usm.queryEvents(startMs, endMs) ?: return emptyList()
        val event = UsageEvents.Event()
        val intervals = ArrayList<TimeInterval>()
        var openStart: Long? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != targetPkg) continue
            val isResume =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
            val isStop =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                        event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
                } else {
                    event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
                }
            if (isResume && openStart == null) {
                openStart = event.timeStamp
            } else if (isStop && openStart != null) {
                if (event.timeStamp > openStart) {
                    intervals.add(TimeInterval(openStart, event.timeStamp))
                }
                openStart = null
            }
        }
        openStart?.let { if (endMs > it) intervals.add(TimeInterval(it, endMs)) }
        return intervals
    }

    private const val YOUTUBE_PKG = "com.google.android.youtube"

    suspend fun queryTodayScreenTime(context: Context): List<AppScreenTimeInfo> {
        val cal =
            Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        return queryScreenTimeForRange(context, cal.timeInMillis, System.currentTimeMillis())
    }

    @Suppress("DEPRECATION")
    suspend fun queryScreenTimeForRange(
        context: Context,
        startMs: Long,
        endMs: Long,
    ): List<AppScreenTimeInfo> = withContext(Dispatchers.IO) {
        if (!hasUsageAccess(context) || endMs <= startMs) return@withContext emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@withContext emptyList()
        val events = usm.queryEvents(startMs, endMs) ?: return@withContext emptyList()
        val event = UsageEvents.Event()
        val openStarts = HashMap<String, Long>()
        val totalsMs = HashMap<String, Long>()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val pkg = event.packageName ?: continue
            if (pkg == context.packageName) continue
            val isResume =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
                } else {
                    event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                }
            val isStop =
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    event.eventType == UsageEvents.Event.ACTIVITY_PAUSED ||
                        event.eventType == UsageEvents.Event.ACTIVITY_STOPPED
                } else {
                    event.eventType == UsageEvents.Event.MOVE_TO_BACKGROUND
                }
            if (isResume) {
                if (pkg !in openStarts) openStarts[pkg] = event.timeStamp
            } else if (isStop) {
                val started = openStarts.remove(pkg)
                if (started != null && event.timeStamp > started) {
                    totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (event.timeStamp - started)
                }
            }
        }
        val now = minOf(endMs, System.currentTimeMillis())
        openStarts.forEach { (pkg, started) ->
            if (now > started) {
                totalsMs[pkg] = (totalsMs[pkg] ?: 0L) + (now - started)
            }
        }
        val pm = context.packageManager
        totalsMs.entries
            .asSequence()
            .mapNotNull { (pkg, fgMs) ->
                val minutes = (fgMs / 60_000L).toInt()
                if (minutes <= 0) return@mapNotNull null
                val hasLauncher = pm.getLaunchIntentForPackage(pkg) != null
                if (!hasLauncher && pkg !in SettingsRepositoryDefaults.fallbackPackages) return@mapNotNull null
                val label =
                    runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrElse { pkg }
                AppScreenTimeInfo(packageName = pkg, appName = label, minutes = minutes)
            }.sortedByDescending { it.minutes }
            .toList()
    }

    private object SettingsRepositoryDefaults {
        val fallbackPackages =
            setOf(
                "com.google.android.youtube",
                "com.instagram.android",
                "com.twitter.android",
                "com.reddit.frontpage",
                "com.whatsapp",
                "com.android.chrome",
            )
    }
}
