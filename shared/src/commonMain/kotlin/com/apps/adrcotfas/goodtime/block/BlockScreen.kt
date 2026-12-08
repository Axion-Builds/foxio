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
package com.apps.adrcotfas.goodtime.block

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.ui.FoxioGroupedCard
import com.apps.adrcotfas.goodtime.ui.FoxioRow
import com.apps.adrcotfas.goodtime.ui.FoxioSectionHeader
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BlockScreen(
    viewModel: BlockViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalFoxioPalette.current
    var showAppPicker by remember { mutableStateOf(false) }
    var showChannelDialog by remember { mutableStateOf(false) }

    LifecycleResumeEffect(Unit) {
        viewModel.refreshAppsAndPermissions()
        onPauseOrDispose { }
    }

    Box(
        modifier =
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    text = "Block & Tokens",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.foreground,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }

            item {
                FoxioGroupedCard {
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text("Focus Tokens", fontSize = 12.sp, color = palette.muted)
                                Text(
                                    text = "${state.tokenBalance}",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = palette.foreground,
                                )
                            }
                            Text(
                                text = "${state.progressMinutes}m / ${state.minutesPerToken}m next",
                                fontSize = 12.sp,
                                color = palette.muted,
                            )
                        }
                        if (state.unlockRemainingMs > 0L) {
                            val remMin = ((state.unlockRemainingMs + 59_999L) / 60_000L).toInt()
                            Text(
                                text = "All-apps pass active · ~${remMin}m left",
                                fontSize = 13.sp,
                                color = palette.accentBreak,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(top = 6.dp),
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.spendToken() },
                            enabled = state.tokenBalance > 0 && state.unlockRemainingMs == 0L,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors =
                            ButtonDefaults.buttonColors(
                                containerColor = palette.foreground,
                                contentColor = palette.background,
                            ),
                        ) {
                            Text(
                                "Spend 1 Token · Unlock All (${state.unlockMinutesPerToken}m)",
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            item { FoxioSectionHeader("Short-Form & Study Shield") }

            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Block Instagram Reels",
                        subtitle = "Keep direct messages and feed accessible",
                        trailing = {
                            Switch(
                                checked = state.settings.blockInstagramReels,
                                onCheckedChange = { checked ->
                                    viewModel.updateBlockerSettings { it.copy(blockInstagramReels = checked) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Block YouTube Shorts",
                        subtitle = "Shield short feeds without blocking lectures",
                        trailing = {
                            Switch(
                                checked = state.settings.blockYouTubeShorts,
                                onCheckedChange = { checked ->
                                    viewModel.updateBlockerSettings { it.copy(blockYouTubeShorts = checked) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Always Block Reels & Shorts",
                        subtitle = "Block Reels & Shorts even when Focus timer is off",
                        trailing = {
                            Switch(
                                checked = state.settings.alwaysBlockShortForm,
                                onCheckedChange = { checked ->
                                    viewModel.updateBlockerSettings { it.copy(alwaysBlockShortForm = checked) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "YouTube Study Filter",
                        subtitle = "Allow lectures during Focus; shield distracting clips",
                        trailing = {
                            Switch(
                                checked = state.settings.youtubeStudyFilterEnabled,
                                onCheckedChange = { checked ->
                                    viewModel.updateBlockerSettings { it.copy(youtubeStudyFilterEnabled = checked) }
                                },
                            )
                        },
                    )
                    FoxioRow(
                        title = "Anti-Tamper Settings Guard",
                        subtitle = "Block Force Stop & Uninstall during Focus",
                        showDivider = false,
                        trailing = {
                            Switch(
                                checked = state.settings.antiTamperSettingsGuard,
                                onCheckedChange = { checked ->
                                    viewModel.updateBlockerSettings { it.copy(antiTamperSettingsGuard = checked) }
                                },
                            )
                        },
                    )
                }
            }

            item { FoxioSectionHeader("Distracting Apps & Channels") }

            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Blocked Apps During Focus",
                        subtitle = "Remains locked if Focus is paused; unlocked on Break",
                        valueText = "${state.settings.distractingPackages.size} selected ›",
                        onClick = { showAppPicker = true },
                    )
                    FoxioRow(
                        title = "Approved Study Channels",
                        subtitle = "Channels that never get interrupted during Focus",
                        valueText = "${state.studyChannels.size} channels ›",
                        showDivider = false,
                        onClick = { showChannelDialog = true },
                    )
                }
            }

            item { FoxioSectionHeader("Permissions & OEM Protection") }

            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Usage Access",
                        subtitle = "Needed for Report wasted time & app blocking",
                        valueText = if (state.permissions.usageAccessGranted) "Enabled" else "Enable ›",
                        valueColor = if (state.permissions.usageAccessGranted) palette.accentBreak else palette.accentWasted,
                        onClick = { viewModel.openUsageAccessSettings() },
                    )
                    FoxioRow(
                        title = "Accessibility Shield",
                        subtitle = "Reels, Shorts, YouTube filter & anti-tamper guard",
                        valueText = if (state.permissions.accessibilityEnabled) "Enabled" else "Enable ›",
                        valueColor = if (state.permissions.accessibilityEnabled) palette.accentBreak else palette.accentWasted,
                        onClick = { viewModel.openAccessibilitySettings() },
                    )
                    if (!state.permissions.accessibilityEnabled) {
                        FoxioRow(
                            title = "Unlock Restricted Settings",
                            subtitle = "Sideloaded APK? Tap → ⋮ (top right) → Allow restricted settings",
                            valueText = "App Info ›",
                            valueColor = palette.muted,
                            onClick = { viewModel.openAppInfoSettings() },
                        )
                    }
                    FoxioRow(
                        title = "Battery Optimization Exemption",
                        subtitle = "Keeps shield & timer active on MIUI / ColorOS / OneUI",
                        valueText = if (state.permissions.ignoringBatteryOptimizations) "Unrestricted" else "Allow ›",
                        valueColor = if (state.permissions.ignoringBatteryOptimizations) palette.accentBreak else palette.accentWasted,
                        showDivider = false,
                        onClick = { viewModel.openBatterySettings() },
                    )
                }
            }
        }
    }

    if (showAppPicker) {
        AlertDialog(
            onDismissRequest = { showAppPicker = false },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.foreground,
            textContentColor = palette.foreground,
            title = { Text("Distracting Apps") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(state.installedApps.size) { index ->
                        val app = state.installedApps[index]
                        val checked = app.packageName in state.settings.distractingPackages
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.appName, fontSize = 14.sp, color = palette.foreground)
                                Text(app.packageName, fontSize = 11.sp, color = palette.muted)
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { viewModel.toggleDistractingPackage(app.packageName) },
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppPicker = false }) { Text("Done") }
            },
        )
    }

    if (showChannelDialog) {
        var newChannel by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showChannelDialog = false },
            containerColor = palette.surfaceElevated,
            titleContentColor = palette.foreground,
            textContentColor = palette.foreground,
            title = { Text("Approved Study Channels") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newChannel,
                            onValueChange = { newChannel = it },
                            label = { Text("Channel name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = {
                                if (newChannel.isNotBlank()) {
                                    viewModel.addStudyChannel(newChannel)
                                    newChannel = ""
                                }
                            },
                        ) {
                            Text("Add")
                        }
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                    ) {
                        state.studyChannels.forEach { ch ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(ch.displayName, fontSize = 14.sp, color = palette.foreground)
                                TextButton(onClick = { viewModel.removeStudyChannel(ch.channelKey) }) {
                                    Text("Remove", color = palette.accentWasted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showChannelDialog = false }) { Text("Close") }
            },
        )
    }
}
