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
package com.apps.adrcotfas.goodtime.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.apps.adrcotfas.goodtime.bl.TimeProvider
import com.apps.adrcotfas.goodtime.data.foxio.FoxioRepository
import com.apps.adrcotfas.goodtime.data.foxio.ShieldEventEntity
import com.apps.adrcotfas.goodtime.data.local.LocalDataRepository
import com.apps.adrcotfas.goodtime.data.model.Session
import com.apps.adrcotfas.goodtime.data.settings.SettingsRepository
import com.apps.adrcotfas.goodtime.platform.AppScreenTimeInfo
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

data class FoxioReportUiState(
    val range: FoxioReportRange = FoxioReportRange.TODAY,
    val summary: FoxioReportSummary =
        FoxioReportSummary(
            totalFocusedMinutes = 0,
            totalWastedMinutes = 0,
            totalBlockedCount = 0,
            goalPercent = 0,
            chartBars = emptyList(),
            subjectBreakdowns = emptyList(),
            wastedApps = emptyList(),
        ),
    val streakDays: Int = 0,
    val sessions: List<Session> = emptyList(),
    val shieldEvents: List<ShieldEventEntity> = emptyList(),
    val screenTimeApps: List<AppScreenTimeInfo> = emptyList(),
    val selectedScreenTimeDayOffset: Int? = 0,
    val hasUsageAccess: Boolean = false,
)

class FoxioReportViewModel(
    localDataRepo: LocalDataRepository,
    foxioRepository: FoxioRepository,
    settingsRepository: SettingsRepository,
    private val blockerBridge: BlockerBridge,
    private val timeProvider: TimeProvider,
) : ViewModel() {
    private val tz = TimeZone.currentSystemDefault()
    private val today: LocalDate
        get() = Instant.fromEpochMilliseconds(timeProvider.now()).toLocalDateTime(tz).date

    private val selectedRange = MutableStateFlow(FoxioReportRange.TODAY)
    private val selectedScreenTimeDayOffset = MutableStateFlow<Int?>(0)
    private val usageAccessGranted = MutableStateFlow(false)
    private val screenTimeAppsFlow = MutableStateFlow<List<AppScreenTimeInfo>>(emptyList())
    private val currentDateFlow = MutableStateFlow(today)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<FoxioReportUiState> =
        currentDateFlow
            .flatMapLatest { currentToday ->
                val thirtyDaysAgoIso = currentToday.minus(DatePeriod(days = 30)).toString()
                val thirtyDaysAgoMs = timeProvider.now() - (30L * 24L * 3600L * 1000L)
                combine(
                    selectedRange,
                    localDataRepo.selectAllSessions(),
                    foxioRepository.observeUsageSince(thirtyDaysAgoIso),
                    foxioRepository.observeShieldEventsSince(thirtyDaysAgoMs),
                    settingsRepository.settings,
                    usageAccessGranted,
                    screenTimeAppsFlow,
                    selectedScreenTimeDayOffset,
                ) { values ->
                    @Suppress("UNCHECKED_CAST")
                    val range = values[0] as FoxioReportRange

                    @Suppress("UNCHECKED_CAST")
                    val sessions = values[1] as List<Session>

                    @Suppress("UNCHECKED_CAST")
                    val usages = values[2] as List<com.apps.adrcotfas.goodtime.data.foxio.DailyAppUsageEntity>

                    @Suppress("UNCHECKED_CAST")
                    val events = values[3] as List<ShieldEventEntity>
                    val appSettings = values[4] as com.apps.adrcotfas.goodtime.data.settings.AppSettings
                    val hasUsage = values[5] as Boolean

                    @Suppress("UNCHECKED_CAST")
                    val screenTimeApps = values[6] as List<AppScreenTimeInfo>
                    val dayOffset = values[7] as Int?

                    val summary =
                        FoxioReportAggregator.aggregate(
                            range = range,
                            today = currentToday,
                            sessions = sessions,
                            usages = usages,
                            dailyGoalMinutes = appSettings.foxioBlocker.dailyFocusGoalMinutes,
                            timeZone = tz,
                        )
                    FoxioReportUiState(
                        range = range,
                        summary = summary,
                        streakDays = computeStreakDays(currentToday, sessions),
                        sessions = sessions.take(150),
                        shieldEvents = events.take(100),
                        screenTimeApps = screenTimeApps,
                        selectedScreenTimeDayOffset = dayOffset,
                        hasUsageAccess = hasUsage,
                    )
                }
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), FoxioReportUiState())

    fun selectRange(range: FoxioReportRange) {
        selectedRange.value = range
        selectedScreenTimeDayOffset.value = if (range == FoxioReportRange.TODAY) 0 else null
        viewModelScope.launch {
            loadScreenTime()
        }
    }

    fun selectScreenTimeDay(dayOffset: Int?) {
        selectedScreenTimeDayOffset.value = dayOffset
        viewModelScope.launch {
            loadScreenTime()
        }
    }

    fun refreshUsageStats() {
        currentDateFlow.value = today
        viewModelScope.launch {
            // Defer slightly so the navigation enter animation completes without IPC/DB contention
            delay(180L)
            val granted = withContext(Dispatchers.IO) { blockerBridge.getPermissionStatus().usageAccessGranted }
            usageAccessGranted.value = granted
            blockerBridge.syncTodayUsageStats()
            loadScreenTime()
        }
    }

    private suspend fun loadScreenTime() {
        val currentToday = today
        val offset = selectedScreenTimeDayOffset.value
        val range = selectedRange.value
        val (startMs, endMs) =
            if (offset != null) {
                val targetDay = currentToday.minus(DatePeriod(days = offset))
                val start = targetDay.atStartOfDayIn(tz).toEpochMilliseconds()
                val end = targetDay.plus(DatePeriod(days = 1)).atStartOfDayIn(tz).toEpochMilliseconds()
                start to minOf(end, timeProvider.now())
            } else {
                val startDay = currentToday.minus(DatePeriod(days = (range.days - 1).coerceAtLeast(0)))
                val start = startDay.atStartOfDayIn(tz).toEpochMilliseconds()
                start to timeProvider.now()
            }
        screenTimeAppsFlow.value = blockerBridge.getScreenTimeForRange(startMs, endMs)
    }

    fun openUsageAccessSettings() {
        blockerBridge.openUsageAccessSettings()
    }

    private fun computeStreakDays(
        currentToday: LocalDate,
        sessions: List<Session>,
    ): Int {
        val studyDates =
            sessions
                .asSequence()
                .filter { !it.isArchived && it.isWork && it.duration > 0L }
                .map { Instant.fromEpochMilliseconds(it.timestamp).toLocalDateTime(tz).date }
                .toHashSet()
        var streak = 0
        var cursor = if (currentToday in studyDates) currentToday else currentToday.minus(DatePeriod(days = 1))
        while (cursor in studyDates) {
            streak++
            cursor = cursor.minus(DatePeriod(days = 1))
        }
        return streak
    }
}
