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
package com.apps.adrcotfas.goodtime.blocker

import kotlin.test.Test
import kotlin.test.assertEquals

class UsageOverlapCalculatorTest {
    @Test
    fun `subtracts focus session overlap from youtube foreground usage while preserving non-focus waste`() {
        val m = 60_000L
        val ytIntervals =
            listOf(
                TimeInterval(startMs = 0L, endMs = 60L * m), // 10m before Focus + 50m lecture inside Focus
                TimeInterval(startMs = 120L * m, endMs = 135L * m), // 15m scrolling outside Focus
            )
        val focusSessions =
            listOf(
                TimeInterval(startMs = 10L * m, endMs = 70L * m),
            )

        val wastedMs =
            UsageOverlapCalculator.wastedMsExcludingFocus(
                appForegroundMsFromStats = 75L * m,
                appIntervals = ytIntervals,
                focusIntervals = focusSessions,
                excludeFocusOverlap = true,
            )

        assertEquals(25L * m, wastedMs)
    }

    @Test
    fun `keeps full usage when excludeFocusOverlap is false or no intervals match`() {
        val m = 60_000L
        val wastedMs =
            UsageOverlapCalculator.wastedMsExcludingFocus(
                appForegroundMsFromStats = 45L * m,
                appIntervals = listOf(TimeInterval(0L, 45L * m)),
                focusIntervals = listOf(TimeInterval(0L, 45L * m)),
                excludeFocusOverlap = false,
            )

        assertEquals(45L * m, wastedMs)
    }
}
