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

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.blocker.BlockDecision
import com.apps.adrcotfas.goodtime.blocker.BlockerPolicy
import com.apps.adrcotfas.goodtime.blocker.YouTubeStudyClassifier
import com.apps.adrcotfas.goodtime.blocker.YouTubeVerdict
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
import kotlinx.coroutines.launch
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class FoxioAccessibilityService :
    AccessibilityService(),
    KoinComponent {
    private val timerManager: TimerManager by inject()
    private val settingsRepository: SettingsRepository by inject()
    private val foxioRepository: FoxioRepository by inject()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ytDebounceJob: Job? = null
    private var lastYoutubeTitle: String? = null
    private var currentForegroundPkg: String? = null
    private var lastShieldLaunchedElapsedMs: Long = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        currentForegroundPkg = pkg
        if (pkg != YOUTUBE_PKG) {
            lastYoutubeTitle = null
            ytDebounceJob?.cancel()
        }
        val timerData = timerManager.timerData.value
        val activeTag =
            timerData.getLabelName().let {
                if (it == Label.DEFAULT_LABEL_NAME) "Focus" else it
            }

        serviceScope.launch {
            val blockerSettings = settingsRepository.settings.first().foxioBlocker
            val unlockRemainingMs = foxioRepository.currentUnlockRemainingMs()

            if (pkg in SETTINGS_PACKAGES) {
                val snapshot = collectBoundedSnapshot(rootInActiveWindow)
                val decision =
                    BlockerPolicy.evaluateSettingsScreen(
                        screenText = snapshot.combinedText,
                        timerState = timerData.runtime.state,
                        timerType = timerData.runtime.type,
                        unlockPassRemainingMs = unlockRemainingMs,
                        settings = blockerSettings,
                    )
                if (decision == BlockDecision.BLOCK_SETTINGS_TAMPER) {
                    launchShield(
                        pkg = pkg,
                        appName = "Settings",
                        activeTag = activeTag,
                        mode = FocusShieldActivity.MODE_TAMPER,
                        eventType = "TAMPER_BLOCKED",
                        globalAction = GLOBAL_ACTION_BACK,
                    )
                }
                return@launch
            }

            if (pkg == INSTAGRAM_PKG) {
                val appDecision =
                    BlockerPolicy.evaluateApp(
                        packageName = pkg,
                        timerState = timerData.runtime.state,
                        timerType = timerData.runtime.type,
                        unlockPassRemainingMs = unlockRemainingMs,
                        settings = blockerSettings,
                    )
                if (appDecision == BlockDecision.BLOCK_APP) {
                    launchShield(
                        pkg = pkg,
                        appName = "Instagram",
                        activeTag = activeTag,
                        mode = FocusShieldActivity.MODE_APP,
                        eventType = "APP_BLOCKED",
                        globalAction = GLOBAL_ACTION_HOME,
                    )
                    return@launch
                }

                val snapshot = collectBoundedSnapshot(rootInActiveWindow)
                val isReelsVisible =
                    snapshot.viewIds.any { id ->
                        id.contains("clips_viewer", ignoreCase = true) ||
                            id.contains("reels_viewer", ignoreCase = true) ||
                            id.contains("clips_tab", ignoreCase = true)
                    }
                val reelsDecision =
                    BlockerPolicy.evaluateShortFormSurface(
                        packageName = pkg,
                        isShortFormUiVisible = isReelsVisible,
                        unlockPassRemainingMs = unlockRemainingMs,
                        settings = blockerSettings,
                    )
                if (reelsDecision == BlockDecision.BLOCK_SHORTS_REELS) {
                    launchShield(
                        pkg = pkg,
                        appName = "Instagram Reels",
                        activeTag = activeTag,
                        mode = FocusShieldActivity.MODE_SHORTS,
                        eventType = "REELS_BLOCKED",
                        globalAction = GLOBAL_ACTION_BACK,
                    )
                }
                return@launch
            }

            if (pkg == YOUTUBE_PKG) {
                val snapshot = collectBoundedSnapshot(rootInActiveWindow)
                val isShortsVisible =
                    snapshot.viewIds.any { id ->
                        id.contains("reel_watch", ignoreCase = true) ||
                            id.contains("shorts_player", ignoreCase = true) ||
                            id.contains("reel_player", ignoreCase = true)
                    }
                val shortsDecision =
                    BlockerPolicy.evaluateShortFormSurface(
                        packageName = pkg,
                        isShortFormUiVisible = isShortsVisible,
                        unlockPassRemainingMs = unlockRemainingMs,
                        settings = blockerSettings,
                    )
                if (shortsDecision == BlockDecision.BLOCK_SHORTS_REELS) {
                    lastYoutubeTitle = null
                    launchShield(
                        pkg = pkg,
                        appName = "YouTube Shorts",
                        activeTag = activeTag,
                        mode = FocusShieldActivity.MODE_SHORTS,
                        eventType = "SHORTS_BLOCKED",
                        globalAction = GLOBAL_ACTION_BACK,
                    )
                    return@launch
                }

                val focusBlockingActive =
                    BlockerPolicy.isFocusBlockingActive(
                        timerState = timerData.runtime.state,
                        timerType = timerData.runtime.type,
                        settings = blockerSettings,
                    )
                if (!focusBlockingActive || unlockRemainingMs > 0L) {
                    lastYoutubeTitle = null
                    return@launch
                }

                if (!blockerSettings.youtubeStudyFilterEnabled && pkg in blockerSettings.distractingPackages) {
                    lastYoutubeTitle = null
                    launchShield(
                        pkg = pkg,
                        appName = "YouTube",
                        activeTag = activeTag,
                        mode = FocusShieldActivity.MODE_APP,
                        eventType = "APP_BLOCKED",
                        globalAction = GLOBAL_ACTION_HOME,
                    )
                    return@launch
                }

                val videoTitle = snapshot.youtubeTitle
                val channelName = snapshot.youtubeChannel
                if (!videoTitle.isNullOrBlank() && videoTitle != lastYoutubeTitle) {
                    lastYoutubeTitle = videoTitle
                    ytDebounceJob?.cancel()
                    ytDebounceJob =
                        serviceScope.launch {
                            delay(YOUTUBE_DEBOUNCE_MS)
                            if (currentForegroundPkg != YOUTUBE_PKG) return@launch
                            val latestTimer = timerManager.timerData.value
                            val latestBlocker = settingsRepository.settings.first().foxioBlocker
                            val latestRemaining = foxioRepository.currentUnlockRemainingMs()
                            val stillBlocking =
                                BlockerPolicy.isFocusBlockingActive(
                                    timerState = latestTimer.runtime.state,
                                    timerType = latestTimer.runtime.type,
                                    settings = latestBlocker,
                                )
                            if (!stillBlocking || latestRemaining > 0L) return@launch

                            val approved =
                                foxioRepository
                                    .observeStudyChannels()
                                    .first()
                                    .map { it.channelKey }
                                    .toSet()
                            val verdict =
                                YouTubeStudyClassifier.classify(
                                    title = videoTitle,
                                    channelName = channelName,
                                    isShortsVisible = false,
                                    whitelistedChannels = approved,
                                    filterEnabled = latestBlocker.youtubeStudyFilterEnabled,
                                )
                            if (verdict == YouTubeVerdict.DISTRACTING ||
                                (verdict == YouTubeVerdict.NEUTRAL && pkg in latestBlocker.distractingPackages)
                            ) {
                                lastYoutubeTitle = null
                                launchShield(
                                    pkg = pkg,
                                    appName = "YouTube",
                                    activeTag = activeTag,
                                    mode = FocusShieldActivity.MODE_YOUTUBE_CHECK,
                                    eventType = "YOUTUBE_DISTRACTION_CHECK",
                                    channelName = channelName.orEmpty(),
                                    videoTitle = videoTitle,
                                    globalAction = GLOBAL_ACTION_BACK,
                                )
                            }
                        }
                }
            }
        }
    }

    private suspend fun launchShield(
        pkg: String,
        appName: String,
        activeTag: String,
        mode: String,
        eventType: String,
        channelName: String = "",
        videoTitle: String = "",
        globalAction: Int? = null,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastShieldLaunchedElapsedMs < SHIELD_COOLDOWN_MS) return
        lastShieldLaunchedElapsedMs = now

        globalAction?.let { performGlobalAction(it) }

        val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        foxioRepository.incrementBlockedAttempt(dateIso, pkg, appName)
        foxioRepository.logShieldEvent(
            packageName = pkg,
            appName = appName,
            eventType = eventType,
            detail = "$appName during $activeTag",
        )

        val intent =
            Intent(this, FocusShieldActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(FocusShieldActivity.EXTRA_APP_NAME, appName)
                putExtra(FocusShieldActivity.EXTRA_TAG_NAME, activeTag)
                putExtra(FocusShieldActivity.EXTRA_MODE, mode)
                putExtra(FocusShieldActivity.EXTRA_CHANNEL_NAME, channelName)
                putExtra(FocusShieldActivity.EXTRA_VIDEO_TITLE, videoTitle)
            }
        startActivity(intent)
    }

    override fun onInterrupt() {
        ytDebounceJob?.cancel()
    }

    override fun onDestroy() {
        ytDebounceJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private data class BoundedSnapshot(
        val combinedText: String,
        val viewIds: List<String>,
        val youtubeTitle: String?,
        val youtubeChannel: String?,
    )

    private fun collectBoundedSnapshot(root: AccessibilityNodeInfo?): BoundedSnapshot {
        if (root == null) return BoundedSnapshot("", emptyList(), null, null)
        val texts = ArrayList<String>(24)
        val viewIds = ArrayList<String>(24)
        var ytTitle: String? = null
        var ytChannel: String? = null

        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        queue.add(root to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_BFS_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            runCatching {
                val text = node.text?.toString()?.trim().orEmpty()
                val viewId = node.viewIdResourceName.orEmpty()
                if (text.isNotEmpty()) texts.add(text)
                if (viewId.isNotEmpty()) {
                    viewIds.add(viewId)
                    if (viewId.endsWith("title") && text.length > 8 && ytTitle == null) {
                        ytTitle = text
                    } else if ((viewId.contains("channel_name") || viewId.contains("owner_text")) && text.isNotEmpty() && ytChannel == null) {
                        ytChannel = text
                    }
                }
                if (depth < MAX_BFS_DEPTH) {
                    val count = node.childCount
                    for (i in 0 until count) {
                        node.getChild(i)?.let { queue.add(it to (depth + 1)) }
                    }
                }
            }
        }
        return BoundedSnapshot(
            combinedText = texts.joinToString(" "),
            viewIds = viewIds,
            youtubeTitle = ytTitle,
            youtubeChannel = ytChannel,
        )
    }

    companion object {
        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private val SETTINGS_PACKAGES =
            setOf(
                "com.android.settings",
                "com.google.android.packageinstaller",
                "com.android.packageinstaller",
            )
        private const val MAX_BFS_NODES = 80
        private const val MAX_BFS_DEPTH = 6
        private const val YOUTUBE_DEBOUNCE_MS = 3_000L
        private const val SHIELD_COOLDOWN_MS = 1_500L
    }
}
