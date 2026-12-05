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
package com.apps.adrcotfas.goodtime.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBackgroundPreset
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioClockStyle
import com.apps.adrcotfas.goodtime.data.foxio.FoxioFont
import com.apps.adrcotfas.goodtime.data.foxio.MotionFeel
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.apps.adrcotfas.goodtime.platform.getPlatformConfiguration
import com.apps.adrcotfas.goodtime.ui.FoxioGroupedCard
import com.apps.adrcotfas.goodtime.ui.FoxioHsvColorPickerDialog
import com.apps.adrcotfas.goodtime.ui.FoxioRow
import com.apps.adrcotfas.goodtime.ui.FoxioSectionHeader
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import com.apps.adrcotfas.goodtime.ui.TopBar
import com.apps.adrcotfas.goodtime.ui.foxioFontFamily
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

object FoxioSettingsRules {
    fun clampBlocker(raw: FoxioBlockerSettings): FoxioBlockerSettings = raw.validated()

    fun normalizeSelectedPackages(raw: Set<String>): Set<String> = raw.asSequence().map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

private enum class ActiveColorTarget { HOUR, MINUTE, BREAK }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoxioAppearanceSubScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
    blockerBridge: BlockerBridge = koinInject(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appearance = uiState.settings.foxioAppearance
    val palette = LocalFoxioPalette.current
    var activePicker by remember { mutableStateOf<ActiveColorTarget?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopBar(
                title = "Appearance & Clock",
                onNavigateBack = onNavigateBack,
                showSeparator = false,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FoxioSectionHeader("Clock Face") }
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FoxioClockStyle.entries.forEach { style ->
                        FoxioChoiceChip(
                            label = style.displayName,
                            selected = appearance.clockStyle == style,
                            onClick = { viewModel.updateFoxioAppearance { it.copy(clockStyle = style) } },
                        )
                    }
                }
            }

            item { FoxioSectionHeader("Timer Font (10 Premium OFL)") }
            item {
                FoxioGroupedCard {
                    FoxioFont.entries.forEachIndexed { idx, font ->
                        val previewFamily = foxioFontFamily(font, weight = 300)
                        val selected = appearance.font == font
                        Row(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.updateFoxioAppearance { it.copy(font = font) } }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = font.displayName,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) palette.foreground else palette.muted,
                            )
                            Text(
                                text = "25:00",
                                fontFamily = previewFamily,
                                fontSize = 20.sp,
                                color = if (selected) palette.foreground else palette.muted,
                            )
                        }
                        if (idx != FoxioFont.entries.lastIndex) {
                            Spacer(Modifier.fillMaxWidth().background(palette.hairline).size(0.7.dp))
                        }
                    }
                }
            }

            item { FoxioSectionHeader("Paper & Obsidian Backgrounds") }
            item {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FoxioBackgroundPreset.entries.forEach { bg ->
                        FoxioChoiceChip(
                            label = bg.displayName,
                            selected = appearance.background == bg,
                            onClick = { viewModel.updateFoxioAppearance { it.copy(background = bg) } },
                        )
                    }
                }
            }

            item { FoxioSectionHeader("Digit Colors & Motion") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Hour Color",
                        onClick = { activePicker = ActiveColorTarget.HOUR },
                        trailing = {
                            ColorSwatchDot(appearance.hourColorArgb?.let(::Color) ?: palette.foreground)
                        },
                    )
                    FoxioRow(
                        title = "Minute Color",
                        onClick = { activePicker = ActiveColorTarget.MINUTE },
                        trailing = {
                            ColorSwatchDot(appearance.minuteColorArgb?.let(::Color) ?: palette.muted)
                        },
                    )
                    FoxioRow(
                        title = "Break Accent Color",
                        onClick = { activePicker = ActiveColorTarget.BREAK },
                        trailing = {
                            ColorSwatchDot(Color(appearance.breakColorArgb))
                        },
                    )
                    FoxioRow(
                        title = "Hide Seconds",
                        subtitle = "Show calm minute-level countdown (e.g. 25m)",
                        trailing = {
                            Switch(
                                checked = appearance.hideSeconds,
                                onCheckedChange = { v -> viewModel.updateFoxioAppearance { it.copy(hideSeconds = v) } },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Motion Feel",
                        valueText = appearance.motionFeel.displayName,
                        onClick = {
                            val list = MotionFeel.entries
                            val next = list[(list.indexOf(appearance.motionFeel) + 1) % list.size]
                            viewModel.updateFoxioAppearance { it.copy(motionFeel = next) }
                        },
                    )
                    FoxioRow(
                        title = "Animated Launch Mark",
                        subtitle = "Show Foxio hourglass reveal on cold open",
                        trailing = {
                            Switch(
                                checked = appearance.launchAnimationEnabled,
                                onCheckedChange = { v ->
                                    viewModel.updateFoxioAppearance { it.copy(launchAnimationEnabled = v) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Status Bar Live Timer",
                        subtitle = "Android 16 live status chip; notification timer on 8–15",
                        trailing = {
                            Switch(
                                checked = appearance.statusBarLiveTimerEnabled,
                                onCheckedChange = { v ->
                                    viewModel.updateFoxioAppearance { it.copy(statusBarLiveTimerEnabled = v) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Floating Window Timer Pill",
                        subtitle = "Draggable pill visible over fullscreen lectures",
                        showDivider = false,
                        trailing = {
                            Switch(
                                checked = appearance.floatingPillEnabled,
                                onCheckedChange = { v ->
                                    if (v && !blockerBridge.getPermissionStatus().overlayGranted) {
                                        blockerBridge.openOverlaySettings()
                                    }
                                    viewModel.updateFoxioAppearance { it.copy(floatingPillEnabled = v) }
                                },
                            )
                        },
                    )
                }
            }
        }
    }

    activePicker?.let { target ->
        val (title, currentArgb, defaultColor) =
            when (target) {
                ActiveColorTarget.HOUR -> Triple("Hour Color", appearance.hourColorArgb, palette.foreground)
                ActiveColorTarget.MINUTE -> Triple("Minute Color", appearance.minuteColorArgb, palette.muted)
                ActiveColorTarget.BREAK -> Triple("Break Color", appearance.breakColorArgb, palette.accentBreak)
            }
        FoxioHsvColorPickerDialog(
            title = title,
            initialColorArgb = currentArgb,
            defaultColor = defaultColor,
            onDismiss = { activePicker = null },
            onConfirm = { picked ->
                viewModel.updateFoxioAppearance {
                    when (target) {
                        ActiveColorTarget.HOUR -> it.copy(hourColorArgb = picked)
                        ActiveColorTarget.MINUTE -> it.copy(minuteColorArgb = picked)
                        ActiveColorTarget.BREAK -> it.copy(breakColorArgb = picked ?: 0xFF38BDF8L)
                    }
                }
                activePicker = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoxioDisplayBehaviorSubScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiSettings = uiState.settings.uiSettings
    val goalMin = uiState.settings.foxioBlocker.dailyFocusGoalMinutes
    val platformConfig = getPlatformConfiguration()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopBar(title = "Display & Behavior", onNavigateBack = onNavigateBack, showSeparator = false) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FoxioSectionHeader("Daily Target") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Daily Focus Goal",
                        subtitle = "Tap to cycle 2h – 6h targets for Report %",
                        valueText = "${goalMin / 60}h ${(goalMin % 60).toString().padStart(2, '0')}m",
                        showDivider = false,
                        onClick = {
                            val presets = listOf(120, 180, 240, 300, 360)
                            val next = presets[(presets.indexOf(goalMin) + 1) % presets.size]
                            viewModel.updateFoxioBlocker { it.copy(dailyFocusGoalMinutes = next) }
                        },
                    )
                }
            }
            item { FoxioSectionHeader("Screen & Session") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Keep Screen On",
                        trailing = { Switch(checked = uiSettings.keepScreenOn, onCheckedChange = viewModel::setKeepScreenOn) },
                    )
                    FoxioRow(
                        title = "Fullscreen Mode",
                        trailing = { Switch(checked = uiSettings.fullscreenMode, onCheckedChange = viewModel::setFullscreenMode) },
                    )
                    FoxioRow(
                        title = "OLED Screensaver Drift",
                        trailing = { Switch(checked = uiSettings.screensaverMode, onCheckedChange = viewModel::setScreensaverMode) },
                    )
                    FoxioRow(
                        title = "Flash Screen on Finish",
                        trailing = { Switch(checked = uiState.settings.flashScreen, onCheckedChange = viewModel::setEnableFlashScreen) },
                    )
                    if (platformConfig.supportsShowWhenLocked) {
                        FoxioRow(
                            title = "Show Over Lock Screen",
                            trailing = { Switch(checked = uiSettings.showWhenLocked, onCheckedChange = viewModel::setShowWhenLocked) },
                        )
                    }
                    FoxioRow(
                        title = "Picture-in-Picture Timer",
                        trailing = { Switch(checked = uiSettings.pipMode, onCheckedChange = viewModel::setPipMode) },
                    )
                    FoxioRow(
                        title = "Do Not Disturb During Focus",
                        showDivider = false,
                        trailing = { Switch(checked = uiSettings.dndDuringWork, onCheckedChange = viewModel::setDndDuringWork) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoxioBlockerSettingsSubScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val b = uiState.settings.foxioBlocker
    Scaffold(
        containerColor = Color.Transparent,
        topBar = { TopBar(title = "Blocker & Tokens", onNavigateBack = onNavigateBack, showSeparator = false) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FoxioSectionHeader("Token Economy") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Focus Minutes per Token",
                        subtitle = "Cumulative across sessions",
                        valueText = "${b.minutesPerToken}m ›",
                        onClick = {
                            val opts = listOf(30, 45, 60, 90, 120)
                            val next = opts[(opts.indexOf(b.minutesPerToken) + 1) % opts.size]
                            viewModel.updateFoxioBlocker { it.copy(minutesPerToken = next) }
                        },
                    )
                    FoxioRow(
                        title = "Unlock Pass Duration",
                        subtitle = "1 Token unlocks all blocked apps & Shorts/Reels",
                        valueText = "${b.unlockMinutesPerToken}m ›",
                        showDivider = false,
                        onClick = {
                            val opts = listOf(3, 5, 10, 15)
                            val next = opts[(opts.indexOf(b.unlockMinutesPerToken) + 1) % opts.size]
                            viewModel.updateFoxioBlocker { it.copy(unlockMinutesPerToken = next) }
                        },
                    )
                }
            }
            item { FoxioSectionHeader("Lock Rules") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Keep Apps Locked When Paused",
                        subtitle = "Prevents pause-cheating mid-session",
                        trailing = {
                            Switch(
                                checked = b.keepLockedOnPause,
                                onCheckedChange = { v -> viewModel.updateFoxioBlocker { it.copy(keepLockedOnPause = v) } },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Unlock Apps During Break",
                        trailing = {
                            Switch(
                                checked = b.unlockRegularAppsOnBreak,
                                onCheckedChange = { v ->
                                    viewModel.updateFoxioBlocker { it.copy(unlockRegularAppsOnBreak = v) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Anti-Tamper Settings Guard",
                        showDivider = false,
                        trailing = {
                            Switch(
                                checked = b.antiTamperSettingsGuard,
                                onCheckedChange = { v ->
                                    viewModel.updateFoxioBlocker { it.copy(antiTamperSettingsGuard = v) }
                                },
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchDot(color: Color) {
    val palette = LocalFoxioPalette.current
    Box(
        modifier =
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.25.dp, palette.foreground.copy(alpha = 0.30f), CircleShape),
    )
}

@Composable
private fun FoxioChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalFoxioPalette.current
    Box(
        modifier =
        Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) palette.foreground else palette.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = if (selected) palette.background else palette.foreground,
        )
    }
}
