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
import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.bl.TimerManager
import com.apps.adrcotfas.goodtime.blocker.BlockDecision
import com.apps.adrcotfas.goodtime.blocker.BlockerPolicy
import com.apps.adrcotfas.goodtime.blocker.ShortFormDetector
import com.apps.adrcotfas.goodtime.blocker.YouTubeStudyClassifier
import com.apps.adrcotfas.goodtime.blocker.YouTubeVerdict
import com.apps.adrcotfas.goodtime.data.foxio.FocusTokenCalculator
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.foxio.TokenWalletEntity
import com.apps.adrcotfas.goodtime.data.model.Label
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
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
    private val timeProvider: TimeProvider by inject()

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var ytDebounceJob: Job? = null
    private var lastYoutubeTitle: String? = null
    private var currentForegroundPkg: String? = null
    private var lastShieldLaunchedElapsedMs: Long = 0L

    @Volatile
    private var cachedBlockerSettings = FoxioBlockerSettings()

    @Volatile
    private var cachedWallet = TokenWalletEntity()

    @Volatile
    private var cachedStudyChannelKeys: Set<String> = emptySet()

    override fun onServiceConnected() {
        super.onServiceConnected()
        serviceScope.launch {
            settingsRepository.settings.collectLatest { appSettings ->
                cachedBlockerSettings = appSettings.foxioBlocker
            }
        }
        serviceScope.launch {
            foxioRepository.observeWallet().collectLatest { wallet ->
                cachedWallet = wallet
            }
        }
        serviceScope.launch {
            foxioRepository.observeStudyChannels().collectLatest { channels ->
                cachedStudyChannelKeys = channels.map { it.channelKey }.toSet()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val pkg = event?.packageName?.toString() ?: return
        currentForegroundPkg = pkg
        if (pkg != YOUTUBE_PKG) {
            lastYoutubeTitle = null
            ytDebounceJob?.cancel()
        }

        val blockerSettings = cachedBlockerSettings
        val wallet = cachedWallet
        val unlockRemainingMs =
            FocusTokenCalculator.unlockRemainingMs(
                unlockStartedElapsedMs = wallet.unlockStartedElapsedMs,
                nowElapsedMs = timeProvider.elapsedRealtime(),
                passDurationMs = wallet.unlockDurationMs,
            )
        val timerData = timerManager.timerData.value
        val activeTag =
            timerData.getLabelName().let {
                if (it == Label.DEFAULT_LABEL_NAME) "Focus" else it
            }

        // Snapshot synchronously on the Accessibility callback before any coroutine switch
        val snapshot = collectBoundedSnapshot(root = rootInActiveWindow, eventSource = event.source)

        if (pkg in SETTINGS_PACKAGES) {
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
            return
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
                return
            }

            val isReelsVisible =
                ShortFormDetector.isInstagramReelsVisible(
                    viewIds = snapshot.viewIds,
                    contentDescriptions = snapshot.contentDescriptions,
                    selectedTabLabels = snapshot.selectedTabLabels,
                )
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
            return
        }

        if (pkg == YOUTUBE_PKG) {
            val isShortsVisible =
                ShortFormDetector.isYouTubeShortsVisible(
                    viewIds = snapshot.viewIds,
                    contentDescriptions = snapshot.contentDescriptions,
                    selectedTabLabels = snapshot.selectedTabLabels,
                )
            val shortsDecision =
                BlockerPolicy.evaluateShortFormSurface(
                    packageName = pkg,
                    isShortFormUiVisible = isShortsVisible,
                    unlockPassRemainingMs = unlockRemainingMs,
                    settings = blockerSettings,
                )
            if (shortsDecision == BlockDecision.BLOCK_SHORTS_REELS) {
                lastYoutubeTitle = null
                ytDebounceJob?.cancel()
                launchShield(
                    pkg = pkg,
                    appName = "YouTube Shorts",
                    activeTag = activeTag,
                    mode = FocusShieldActivity.MODE_SHORTS,
                    eventType = "SHORTS_BLOCKED",
                    globalAction = GLOBAL_ACTION_BACK,
                )
                return
            }

            val focusBlockingActive =
                BlockerPolicy.isFocusBlockingActive(
                    timerState = timerData.runtime.state,
                    timerType = timerData.runtime.type,
                    settings = blockerSettings,
                )
            if (!focusBlockingActive || unlockRemainingMs > 0L) {
                lastYoutubeTitle = null
                return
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
                return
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
                        val latestBlocker = cachedBlockerSettings
                        val latestWallet = cachedWallet
                        val latestRemaining =
                            FocusTokenCalculator.unlockRemainingMs(
                                unlockStartedElapsedMs = latestWallet.unlockStartedElapsedMs,
                                nowElapsedMs = timeProvider.elapsedRealtime(),
                                passDurationMs = latestWallet.unlockDurationMs,
                            )
                        val stillBlocking =
                            BlockerPolicy.isFocusBlockingActive(
                                timerState = latestTimer.runtime.state,
                                timerType = latestTimer.runtime.type,
                                settings = latestBlocker,
                            )
                        if (!stillBlocking || latestRemaining > 0L) return@launch

                        val verdict =
                            YouTubeStudyClassifier.classify(
                                title = videoTitle,
                                channelName = channelName,
                                isShortsVisible = false,
                                whitelistedChannels = cachedStudyChannelKeys,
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

    private fun launchShield(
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

        serviceScope.launch {
            val dateIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            foxioRepository.incrementBlockedAttempt(dateIso, pkg, appName)
            foxioRepository.logShieldEvent(
                packageName = pkg,
                appName = appName,
                eventType = eventType,
                detail = "$appName during $activeTag",
            )
        }

        val intent =
            Intent(this, FocusShieldActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(FocusShieldActivity.EXTRA_APP_NAME, appName)
                putExtra(FocusShieldActivity.EXTRA_TAG_NAME, activeTag)
                putExtra(FocusShieldActivity.EXTRA_MODE, mode)
                putExtra(FocusShieldActivity.EXTRA_CHANNEL_NAME, channelName)
                putExtra(FocusShieldActivity.EXTRA_VIDEO_TITLE, videoTitle)
            }
        runCatching { startActivity(intent) }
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
        val contentDescriptions: List<String>,
        val selectedTabLabels: List<String>,
        val youtubeTitle: String?,
        val youtubeChannel: String?,
    )

    private fun collectBoundedSnapshot(
        root: AccessibilityNodeInfo?,
        eventSource: AccessibilityNodeInfo?,
    ): BoundedSnapshot {
        val texts = ArrayList<String>(48)
        val viewIds = ArrayList<String>(64)
        val contentDescriptions = ArrayList<String>(48)
        val selectedTabs = ArrayList<String>(6)
        var ytTitle: String? = null
        var ytChannel: String? = null

        val queue = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        if (root != null) queue.add(root to 0)
        if (eventSource != null && eventSource !== root) queue.add(eventSource to 0)
        var visited = 0

        while (queue.isNotEmpty() && visited < MAX_BFS_NODES) {
            val (node, depth) = queue.removeFirst()
            visited++
            runCatching {
                val text = node.text?.toString()?.trim().orEmpty()
                val desc = node.contentDescription?.toString()?.trim().orEmpty()
                val viewId = node.viewIdResourceName.orEmpty()
                if (text.isNotEmpty()) texts.add(text)
                if (desc.isNotEmpty()) contentDescriptions.add(desc)
                if (node.isSelected) {
                    if (text.isNotEmpty()) selectedTabs.add(text)
                    if (desc.isNotEmpty()) selectedTabs.add(desc)
                    val selChildCount = node.childCount.coerceAtMost(4)
                    for (i in 0 until selChildCount) {
                        node.getChild(i)?.let { child ->
                            child.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { selectedTabs.add(it) }
                            child.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { selectedTabs.add(it) }
                        }
                    }
                }
                if (viewId.isNotEmpty()) {
                    viewIds.add(viewId)
                    if ((viewId.endsWith("title") || viewId.contains("video_title")) && text.length > 8 && ytTitle == null) {
                        ytTitle = text
                    } else if ((viewId.contains("channel_name") || viewId.contains("owner_text")) && text.isNotEmpty() && ytChannel == null) {
                        ytChannel = text
                    }
                } else if (ytTitle == null && text.length in 14..180 && desc.isEmpty() && !node.isClickable) {
                    val lower = text.lowercase()
                    if (lower !in UI_CHROME_LABELS && !lower.endsWith("views") && !lower.endsWith("ago")) {
                        ytTitle = text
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
            contentDescriptions = contentDescriptions,
            selectedTabLabels = selectedTabs,
            youtubeTitle = ytTitle,
            youtubeChannel = ytChannel,
        )
    }

    companion object {
        private const val YOUTUBE_PKG = "com.google.android.youtube"
        private const val INSTAGRAM_PKG = "com.instagram.android"
        private val UI_CHROME_LABELS =
            setOf("subscribe", "subscribed", "share", "remix", "download", "save", "comments", "shorts", "home", "subscriptions", "you")
        private val SETTINGS_PACKAGES =
            setOf(
                "com.android.settings",
                "com.google.android.packageinstaller",
                "com.android.packageinstaller",
            )
        private const val MAX_BFS_NODES = 320
        private const val MAX_BFS_DEPTH = 18
        private const val YOUTUBE_DEBOUNCE_MS = 3_000L
        private const val SHIELD_COOLDOWN_MS = 1_500L
    }
}
