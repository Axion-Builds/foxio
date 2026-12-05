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

import com.apps.adrcotfas.goodtime.data.foxio.DailyAppUsageEntity
import com.apps.adrcotfas.goodtime.data.model.Session
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class FoxioReportAggregationTest {
    @Test
    fun `aggregates focus by subject and wasted by app across Today 7D and 30D without inflating wasted`() {
        val today = LocalDate.parse("2026-12-05")
        val todayMorning = today.atTime(9, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()
        val fiveDaysAgo = LocalDate.parse("2026-12-01").atTime(14, 0).toInstant(TimeZone.UTC).toEpochMilliseconds()

        val sessions =
            listOf(
                Session(id = 1, timestamp = todayMorning, duration = 60L, interruptions = 0L, label = "Science", notes = "", isWork = true, isArchived = false),
                Session(id = 2, timestamp = todayMorning + 3_600_000L, duration = 52L, interruptions = 0L, label = "Science", notes = "", isWork = true, isArchived = false),
                Session(id = 3, timestamp = todayMorning + 7_200_000L, duration = 50L, interruptions = 0L, label = "Coding", notes = "", isWork = true, isArchived = false),
                // Break session shouldn't inflate subject focus study minutes
                Session(id = 4, timestamp = todayMorning + 9_000_000L, duration = 10L, interruptions = 0L, label = "Coding", notes = "", isWork = false, isArchived = false),
                // Session 4 days ago included in 7D and 30D
                Session(id = 5, timestamp = fiveDaysAgo, duration = 45L, interruptions = 0L, label = "Math", notes = "", isWork = true, isArchived = false),
            )
        val usages =
            listOf(
                DailyAppUsageEntity(dateIso = "2026-12-05", packageName = "com.instagram.android", appName = "Instagram", wastedMinutes = 52, blockedCount = 9),
                DailyAppUsageEntity(dateIso = "2026-12-05", packageName = "com.google.android.youtube", appName = "YouTube", wastedMinutes = 34, blockedCount = 5),
                DailyAppUsageEntity(dateIso = "2026-12-01", packageName = "com.instagram.android", appName = "Instagram", wastedMinutes = 40, blockedCount = 4),
            )

        val todayReport =
            FoxioReportAggregator.aggregate(
                range = FoxioReportRange.TODAY,
                today = today,
                sessions = sessions,
                usages = usages,
                dailyGoalMinutes = 240,
                timeZone = TimeZone.UTC,
            )
        assertEquals(162, todayReport.totalFocusedMinutes)
        assertEquals(86, todayReport.totalWastedMinutes)
        assertEquals(14, todayReport.totalBlockedCount)
        assertEquals("Science", todayReport.subjectBreakdowns.first().labelName)
        assertEquals(112, todayReport.subjectBreakdowns.first().focusedMinutes)
        assertEquals(2, todayReport.subjectBreakdowns.first().sessionCount)
        assertEquals(2, todayReport.subjectBreakdowns.size)

        val sevenDayReport =
            FoxioReportAggregator.aggregate(
                range = FoxioReportRange.SEVEN_DAYS,
                today = today,
                sessions = sessions,
                usages = usages,
                dailyGoalMinutes = 240,
                timeZone = TimeZone.UTC,
            )
        assertEquals(207, sevenDayReport.totalFocusedMinutes)
        assertEquals(126, sevenDayReport.totalWastedMinutes)
        assertEquals(3, sevenDayReport.subjectBreakdowns.size)
        assertEquals(92, sevenDayReport.wastedApps.first().wastedMinutes)

        val thirtyDayReport =
            FoxioReportAggregator.aggregate(
                range = FoxioReportRange.THIRTY_DAYS,
                today = today,
                sessions = sessions,
                usages = usages,
                dailyGoalMinutes = 240,
                timeZone = TimeZone.UTC,
            )
        assertEquals(30, thirtyDayReport.chartBars.size)
    }
}
