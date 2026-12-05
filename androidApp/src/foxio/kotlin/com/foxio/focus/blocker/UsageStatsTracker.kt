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
import com.apps.adrcotfas.goodtime.data.foxio.DailyAppUsageEntity
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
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
    ) {
        if (!hasUsageAccess(context)) return
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return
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
                val totalFgMs = pkgStats.maxOfOrNull { it.totalTimeInForeground } ?: 0L
                val minutes = (totalFgMs / 60_000L).toInt()
                if (minutes <= 0) return@forEach
                val label =
                    runCatching {
                        val appInfo = pm.getApplicationInfo(pkg, 0)
                        pm.getApplicationLabel(appInfo).toString()
                    }.getOrElse { pkg }
                val prevBlocked = existingByPkg[pkg]?.blockedCount ?: 0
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
}
