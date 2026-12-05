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

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import com.apps.adrcotfas.goodtime.MainActivity
import com.apps.adrcotfas.goodtime.app.R
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.blocker.BlockDecision
import com.apps.adrcotfas.goodtime.blocker.BlockerPolicy
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.model.Label
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class BlockerMonitorService :
    Service(),
    KoinComponent {
    private val timerManager: TimerManager by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val foxioRepository: FoxioRepository by inject()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null
    private var lastShieldElapsedMs: Long = 0L
    private var cachedForegroundPkg: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startMonitorLoopIfNeeded()
        return START_STICKY
    }

    private fun startMonitorLoopIfNeeded() {
        if (monitorJob?.isActive == true) return
        monitorJob =
            scope.launch {
                while (isActive) {
                    val data = timerManager.timerData.value
                    val blockerSettings = settingsRepository.settings.first().foxioBlocker
                    if (!BlockerPolicy.isFocusBlockingActive(data.runtime.state, data.runtime.type, blockerSettings)) {
                        stopSelf()
                        break
                    }

                    val unlockRemainingMs = foxioRepository.currentUnlockRemainingMs()
                    val queriedPkg = UsageStatsTracker.queryForegroundPackage(this@BlockerMonitorService)
                    if (queriedPkg != null) {
                        cachedForegroundPkg = queriedPkg
                    }
                    val fgPkg = cachedForegroundPkg
                    val accessibilityActive = AndroidFoxioBlockerBridge.isAccessibilityServiceEnabled(this@BlockerMonitorService)
                    val skipScopedPkg = accessibilityActive && fgPkg in ACCESSIBILITY_SCOPED_PACKAGES
                    if (fgPkg != null && fgPkg != packageName && !skipScopedPkg) {
                        val decision =
                            BlockerPolicy.evaluateApp(
                                packageName = fgPkg,
                                timerState = data.runtime.state,
                                timerType = data.runtime.type,
                                unlockPassRemainingMs = unlockRemainingMs,
                                settings = blockerSettings,
                            )
                        if (decision == BlockDecision.BLOCK_APP) {
                            launchShieldForApp(fgPkg, data.getLabelName())
                        }
                    }
                    delay(POLL_INTERVAL_MS)
                }
            }
    }

    private suspend fun launchShieldForApp(pkg: String, rawLabel: String) {
        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastShieldElapsedMs < SHIELD_DEBOUNCE_MS) return
        lastShieldElapsedMs = nowElapsed
        val nowWall = System.currentTimeMillis()

        val appName =
            runCatching {
                val info = packageManager.getApplicationInfo(pkg, 0)
                packageManager.getApplicationLabel(info).toString()
            }.getOrElse { pkg }
        val activeTag = if (rawLabel == Label.DEFAULT_LABEL_NAME) "Focus" else rawLabel
        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(nowWall))
        foxioRepository.incrementBlockedAttempt(dateIso, pkg, appName)
        foxioRepository.logShieldEvent(
            packageName = pkg,
            appName = appName,
            eventType = "APP_BLOCKED",
            detail = "$appName blocked during $activeTag",
        )

        startActivity(
            Intent(this, FocusShieldActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(FocusShieldActivity.EXTRA_APP_NAME, appName)
                putExtra(FocusShieldActivity.EXTRA_TAG_NAME, activeTag)
                putExtra(FocusShieldActivity.EXTRA_MODE, FocusShieldActivity.MODE_APP)
            },
        )
    }

    private fun buildNotification(): Notification {
        val tapIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_foxio_hourglass)
            .setContentTitle("Foxio Focus Shield Active")
            .setContentText("Distracting apps stay locked until Focus ends")
            .setContentIntent(tapIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun ensureNotificationChannel() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        val existing = mgr.getNotificationChannel(CHANNEL_ID)
        if (existing == null) {
            mgr.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Foxio Blocker Shield",
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Keeps distracting apps blocked during active or paused Focus sessions."
                },
            )
        }
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "foxio_blocker_shield"
        private const val NOTIFICATION_ID = 4910
        private const val POLL_INTERVAL_MS = 1_500L
        private const val SHIELD_DEBOUNCE_MS = 2_000L
        private val ACCESSIBILITY_SCOPED_PACKAGES =
            setOf(
                "com.instagram.android",
                "com.google.android.youtube",
            )
    }
}
