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
package com.foxio.focus.overlay

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.apps.adrcotfas.goodtime.MainActivity
import com.apps.adrcotfas.goodtime.app.R
import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.bl.getBaseTime
import com.apps.adrcotfas.goodtime.bl.isActive
import com.apps.adrcotfas.goodtime.bl.isPaused
import com.apps.adrcotfas.goodtime.common.formatMillisToTime
import com.apps.adrcotfas.goodtime.data.model.Label
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import kotlin.math.abs

class FloatingTimerPillService :
    Service(),
    KoinComponent {
    private val timerManager: TimerManager by inject()
    private val timeProvider: TimeProvider by inject()

    private var windowManager: WindowManager? = null
    private var pillContainer: LinearLayout? = null
    private var dotView: TextView? = null
    private var timeTextView: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val tickRunnable =
        object : Runnable {
            override fun run() {
                updatePillText()
                handler.postDelayed(this, 1_000L)
            }
        }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannel()
        val notif = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(PILL_NOTIFICATION_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(PILL_NOTIFICATION_ID, notif)
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        ensurePillAttached()
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
        return START_STICKY
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun ensurePillAttached() {
        if (pillContainer != null) return
        val wm = getSystemService(WINDOW_SERVICE) as? WindowManager ?: return
        windowManager = wm

        val density = resources.displayMetrics.density
        val padH = (12 * density).toInt()
        val padV = (7 * density).toInt()

        val bg =
            GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = 999f
                setColor(Color.parseColor("#E6141418"))
                setStroke((1 * density).toInt().coerceAtLeast(1), Color.parseColor("#2EFFFFFF"))
            }

        val dot =
            TextView(this).apply {
                text = "●"
                textSize = 9f
                setTextColor(Color.parseColor("#F97316"))
                setPadding(0, 0, (6 * density).toInt(), 0)
            }

        val timeView =
            TextView(this).apply {
                textSize = 13f
                typeface = Typeface.MONOSPACE
                setTextColor(Color.parseColor("#FAFAFA"))
                letterSpacing = 0.03f
            }

        val container =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = bg
                setPadding(padH, padV, padH, padV)
                addView(dot)
                addView(timeView)
            }

        val params =
            WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                x = (20 * density).toInt()
                y = (110 * density).toInt()
            }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initX = 0
        var initY = 0
        var touchX = 0f
        var touchY = 0f
        var moved = false
        var dismissedByLongPress = false
        val longPressHideRunnable =
            Runnable {
                if (!moved) {
                    dismissedByLongPress = true
                    stopSelf()
                }
            }

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x
                    initY = params.y
                    touchX = event.rawX
                    touchY = event.rawY
                    moved = false
                    dismissedByLongPress = false
                    handler.removeCallbacks(longPressHideRunnable)
                    handler.postDelayed(longPressHideRunnable, 450L)
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchX).toInt()
                    val dy = (event.rawY - touchY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                        handler.removeCallbacks(longPressHideRunnable)
                    }
                    val metrics = resources.displayMetrics
                    val maxX = (metrics.widthPixels - container.width).coerceAtLeast(0)
                    val maxY = (metrics.heightPixels - container.height).coerceAtLeast(0)
                    params.x = (initX + dx).coerceIn(0, maxX)
                    params.y = (initY + dy).coerceIn(0, maxY)
                    wm.updateViewLayout(container, params)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(longPressHideRunnable)
                    if (!moved && !dismissedByLongPress) {
                        startActivity(
                            Intent(this@FloatingTimerPillService, MainActivity::class.java).apply {
                                this.flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NEW_TASK
                            },
                        )
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(longPressHideRunnable)
                    true
                }

                else -> false
            }
        }

        wm.addView(container, params)
        pillContainer = container
        dotView = dot
        timeTextView = timeView
    }

    private fun updatePillText() {
        val data = timerManager.timerData.value
        if (!data.runtime.state.isActive) {
            stopSelf()
            return
        }
        val millis = data.getBaseTime(timeProvider).coerceAtLeast(0L)
        val isBreak = data.runtime.type != TimerType.FOCUS
        val isPaused = data.runtime.state.isPaused
        dotView?.setTextColor(
            Color.parseColor(
                when {
                    isPaused -> "#94A3B8"
                    isBreak -> "#38BDF8"
                    else -> "#F97316"
                },
            ),
        )
        pillContainer?.alpha = if (isPaused) 0.78f else 1f
        val rawTag = data.getLabelName()
        val tag = if (isBreak) {
            "Break"
        } else if (rawTag == Label.DEFAULT_LABEL_NAME) {
            "Focus"
        } else {
            rawTag
        }
        val stateSuffix = if (isPaused) " (Paused)" else ""
        timeTextView?.text = "$tag · ${formatMillisToTime(millis)}$stateSuffix"
    }

    private fun buildNotification(): Notification {
        val tapIntent =
            PendingIntent.getActivity(
                this,
                1,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_foxio_hourglass)
            .setContentTitle("Foxio Floating Timer")
            .setContentText("Showing timer pill over active apps")
            .setContentIntent(tapIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
    }

    private fun ensureChannel() {
        val mgr = getSystemService(NotificationManager::class.java) ?: return
        if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
            mgr.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Foxio Blocker Shield",
                    NotificationManager.IMPORTANCE_LOW,
                ),
            )
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        pillContainer?.let { view ->
            runCatching { windowManager?.removeView(view) }
        }
        pillContainer = null
        dotView = null
        timeTextView = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "foxio_blocker_shield"
        private const val PILL_NOTIFICATION_ID = 4911
    }
}
