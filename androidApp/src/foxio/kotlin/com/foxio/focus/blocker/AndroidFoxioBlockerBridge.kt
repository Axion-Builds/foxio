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

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.bl.TimerState
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.bl.isActive
import com.apps.adrcotfas.goodtime.blocker.BlockerPolicy
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.apps.adrcotfas.goodtime.platform.BlockerPermissionStatus
import com.apps.adrcotfas.goodtime.platform.InstalledAppInfo
import com.foxio.focus.overlay.FloatingTimerPillService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AndroidFoxioBlockerBridge(
    private val context: Context,
    private val timerManager: TimerManager,
    private val settingsRepository: SettingsRepository,
    private val foxioRepository: FoxioRepository,
    private val ioScope: CoroutineScope,
) : BlockerBridge {
    private var observerStarted = false
    private var lastAwardedStartTime: Long = -1L
    private var lastAwardedMinutes: Long = 0L

    override fun syncMonitoringState() {
        if (!observerStarted) {
            observerStarted = true
            startRuntimeObserver()
        }
    }

    private fun startRuntimeObserver() {
        ioScope.launch {
            combine(
                timerManager.timerData,
                settingsRepository.settings,
            ) { data, settings -> data to settings }
                .distinctUntilChanged { (aData, aSet), (bData, bSet) ->
                    aData.runtime.state == bData.runtime.state &&
                        aData.runtime.type == bData.runtime.type &&
                        aData.runtime.startTime == bData.runtime.startTime &&
                        aData.completedMinutes == bData.completedMinutes &&
                        aSet.foxioBlocker == bSet.foxioBlocker &&
                        aSet.foxioAppearance.floatingPillEnabled == bSet.foxioAppearance.floatingPillEnabled
                }.collectLatest { (data, settings) ->
                    val blockerSettings = settings.foxioBlocker

                    if (data.runtime.type == TimerType.FOCUS) {
                        if (data.runtime.startTime != lastAwardedStartTime) {
                            lastAwardedStartTime = data.runtime.startTime
                            lastAwardedMinutes = 0L
                        }
                        val deltaMin = (data.completedMinutes - lastAwardedMinutes).coerceAtLeast(0L)
                        if (deltaMin > 0L) {
                            lastAwardedMinutes += deltaMin
                            foxioRepository.recordFocusSeconds(
                                addedFocusSec = deltaMin * 60L,
                                minutesPerToken = blockerSettings.minutesPerToken,
                            )
                        }
                    }

                    val shouldBlock =
                        BlockerPolicy.isFocusBlockingActive(
                            timerState = data.runtime.state,
                            timerType = data.runtime.type,
                            settings = blockerSettings,
                        )
                    if (shouldBlock && UsageStatsTracker.hasUsageAccess(context)) {
                        runCatching {
                            ContextCompat.startForegroundService(
                                context,
                                Intent(context, BlockerMonitorService::class.java),
                            )
                        }
                    } else if (!data.runtime.state.isActive || data.runtime.state == TimerState.FINISHED) {
                        context.stopService(Intent(context, BlockerMonitorService::class.java))
                    }

                    val showPill =
                        settings.foxioAppearance.floatingPillEnabled &&
                            Settings.canDrawOverlays(context) &&
                            data.runtime.state.isActive
                    if (showPill) {
                        runCatching { context.startService(Intent(context, FloatingTimerPillService::class.java)) }
                    } else {
                        context.stopService(Intent(context, FloatingTimerPillService::class.java))
                    }
                }
        }
    }

    override fun getPermissionStatus(): BlockerPermissionStatus {
        val usageGranted = UsageStatsTracker.hasUsageAccess(context)
        val accessibilityEnabled = isAccessibilityServiceEnabled()
        val overlayGranted = Settings.canDrawOverlays(context)
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery =
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
        return BlockerPermissionStatus(
            usageAccessGranted = usageGranted,
            accessibilityEnabled = accessibilityEnabled,
            overlayGranted = overlayGranted,
            ignoringBatteryOptimizations = ignoringBattery,
        )
    }

    override suspend fun getInstalledUserApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = pm.queryIntentActivities(launcherIntent, 0)
        resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val appInfo = info.activityInfo.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 &&
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
                val commonDist =
                    pkg == "com.instagram.android" ||
                        pkg == "com.google.android.youtube" ||
                        pkg == "com.twitter.android" ||
                        pkg == "com.reddit.frontpage"
                if (isSystem && !commonDist) return@mapNotNull null
                InstalledAppInfo(
                    packageName = pkg,
                    appName = info.loadLabel(pm).toString(),
                )
            }.distinctBy { it.packageName }
            .sortedBy { it.appName.lowercase() }
    }

    override suspend fun syncTodayUsageStats() {
        UsageStatsTracker.syncTodayUsage(context, settingsRepository, foxioRepository)
    }

    override fun openUsageAccessSettings() {
        launchSettings(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
    }

    override fun openAccessibilitySettings() {
        launchSettings(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    override fun openOverlaySettings() {
        launchSettings(
            Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}"),
            ),
        )
    }

    override fun openBatteryOptimizationSettings() {
        val intent =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Intent(
                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:${context.packageName}"),
                )
            } else {
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            }
        launchSettings(intent)
    }

    private fun launchSettings(intent: Intent) {
        runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = ComponentName(context, FoxioAccessibilityService::class.java).flattenToString()
        val enabled =
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            ).orEmpty()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) }
    }
}
