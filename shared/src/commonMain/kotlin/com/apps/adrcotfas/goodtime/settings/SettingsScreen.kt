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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.common.secondsOfDayToTimerFormat
import com.apps.adrcotfas.goodtime.settings.SettingsViewModel.Companion.firstDayOfWeekOptions
import com.apps.adrcotfas.goodtime.ui.FoxioGroupedCard
import com.apps.adrcotfas.goodtime.ui.FoxioRow
import com.apps.adrcotfas.goodtime.ui.FoxioSectionHeader
import com.apps.adrcotfas.goodtime.ui.TimePicker
import com.apps.adrcotfas.goodtime.ui.TopBar
import com.apps.adrcotfas.goodtime.ui.toSecondOfDay
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.datetime.isoDayNumber
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToUserInterface: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToDefaultLabel: () -> Unit,
    onNavigateToDisplayBehavior: () -> Unit = {},
    onNavigateToBlockerSettings: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToAbout: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val appearance = settings.foxioAppearance
    val blocker = settings.foxioBlocker

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopBar(
                title = "Settings",
                onNavigateBack = onNavigateBack,
                showSeparator = false,
            )
        },
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { FoxioSectionHeader("Appearance & Clock") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Clock Face, Fonts & Paper Themes",
                        subtitle = "${appearance.clockStyle.displayName} · ${appearance.font.displayName} · ${appearance.background.displayName}",
                        valueText = "Customize ›",
                        showDivider = false,
                        onClick = onNavigateToUserInterface,
                    )
                }
            }

            item { FoxioSectionHeader("Timer & Sessions") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Focus & Break Durations",
                        subtitle = "Work/Break length, long breaks & countdown/flow",
                        valueText = "Edit ›",
                        onClick = onNavigateToDefaultLabel,
                    )
                    FoxioRow(
                        title = "Auto-Start Focus",
                        trailing = {
                            Switch(checked = settings.autoStartFocus, onCheckedChange = viewModel::setAutoStartWork)
                        },
                    )
                    FoxioRow(
                        title = "Auto-Start Break",
                        trailing = {
                            Switch(checked = settings.autoStartBreak, onCheckedChange = viewModel::setAutoStartBreak)
                        },
                    )
                    FoxioRow(
                        title = "Start of Workday",
                        valueText = "${secondsOfDayToTimerFormat(settings.workdayStart, uiState.is24HourFormat)} ›",
                        onClick = { viewModel.setShowWorkdayStartPicker(true) },
                    )
                    FoxioRow(
                        title = "First Day of Week",
                        valueText = "${DayOfWeek(settings.firstDayOfWeek).name.lowercase().replaceFirstChar { it.uppercase() }} ›",
                        showDivider = false,
                        onClick = {
                            val idx = firstDayOfWeekOptions.indexOf(DayOfWeek(settings.firstDayOfWeek))
                            val next = firstDayOfWeekOptions[(idx + 1) % firstDayOfWeekOptions.size]
                            viewModel.setFirstDayOfWeek(next.isoDayNumber)
                        },
                    )
                }
            }

            item { FoxioSectionHeader("Focus Shield, Display & Alerts") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Display, Goal & Behavior",
                        subtitle = "Goal ${blocker.dailyFocusGoalMinutes / 60}h · Screen, DND, PiP",
                        valueText = "Open ›",
                        onClick = onNavigateToDisplayBehavior,
                    )
                    FoxioRow(
                        title = "Blocker & Focus Tokens",
                        subtitle = "${blocker.minutesPerToken}m focus = 1 token · ${blocker.unlockMinutesPerToken}m unlock",
                        valueText = "Configure ›",
                        onClick = onNavigateToBlockerSettings,
                    )
                    FoxioRow(
                        title = "Notifications & Reminders",
                        subtitle = "Alarm sounds, vibration, daily focus reminders",
                        valueText = "Open ›",
                        showDivider = false,
                        onClick = onNavigateToNotifications,
                    )
                }
            }

            item { FoxioSectionHeader("Data, Updates & Info") }
            item {
                FoxioGroupedCard {
                    FoxioRow(
                        title = "Backup & Restore",
                        valueText = "Open ›",
                        onClick = onNavigateToBackup,
                    )
                    FoxioRow(
                        title = "Check for Updates",
                        subtitle = "Fetch signed APK from GitHub Releases",
                        valueText = "Check ›",
                        onClick = onCheckUpdates,
                    )
                    FoxioRow(
                        title = "About Foxio",
                        subtitle = "Built on Goodtime Productivity (GPLv3)",
                        valueText = "Info ›",
                        showDivider = false,
                        onClick = onNavigateToAbout,
                    )
                }
            }
        }

        if (uiState.showWorkdayStartPicker) {
            val workdayStart = LocalTime.fromSecondOfDay(uiState.settings.workdayStart)
            val timePickerState =
                rememberTimePickerState(
                    initialHour = workdayStart.hour,
                    initialMinute = workdayStart.minute,
                    is24Hour = uiState.is24HourFormat,
                )
            TimePicker(
                onDismiss = { viewModel.setShowWorkdayStartPicker(false) },
                onConfirm = {
                    viewModel.setWorkDayStart(timePickerState.toSecondOfDay())
                    viewModel.setShowWorkdayStartPicker(false)
                },
                timePickerState = timePickerState,
            )
        }
        if (uiState.showTimePicker) {
            val reminderTime = LocalTime.fromSecondOfDay(settings.productivityReminderSettings.secondOfDay)
            val timePickerState =
                rememberTimePickerState(
                    initialHour = reminderTime.hour,
                    initialMinute = reminderTime.minute,
                    is24Hour = uiState.is24HourFormat,
                )
            TimePicker(
                onDismiss = { viewModel.setShowTimePicker(false) },
                onConfirm = {
                    viewModel.setReminderTime(timePickerState.toSecondOfDay())
                    viewModel.setShowTimePicker(false)
                },
                timePickerState = timePickerState,
            )
        }
    }
}
