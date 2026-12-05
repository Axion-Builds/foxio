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
package com.apps.adrcotfas.goodtime.bl.notifications

import com.apps.adrcotfas.goodtime.bl.DomainLabel
import com.apps.adrcotfas.goodtime.bl.DomainTimerData
import com.apps.adrcotfas.goodtime.bl.TimerRuntimeState
import com.apps.adrcotfas.goodtime.bl.TimerState
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.data.model.Label
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NotificationArchManagerTest {
    private val sampleLabel = DomainLabel(label = Label.defaultLabel().copy(name = "Science"))

    @Test
    fun `api 36 running timer enables promoted ongoing chronometer with showWhen true`() {
        val data =
            DomainTimerData(
                isReady = true,
                label = sampleLabel,
                runtime =
                TimerRuntimeState(
                    startTime = 1_000L,
                    endTime = 1_501_000L,
                    state = TimerState.RUNNING,
                    type = TimerType.FOCUS,
                ),
            )
        val spec =
            LiveTimerNotificationSpec.build(
                data = data,
                sdkInt = 36,
                nowSystemMs = 1_764_920_000_000L,
                nowElapsedMs = 10_000L,
            )
        assertTrue(spec.requestPromotedOngoing)
        assertTrue(spec.usesChronometer)
        assertTrue(spec.showWhen)
        assertNull(spec.shortCriticalText)
    }

    @Test
    fun `api 36 paused timer sets shortCriticalText and hides chronometer`() {
        val data =
            DomainTimerData(
                isReady = true,
                label = sampleLabel,
                runtime =
                TimerRuntimeState(
                    timeAtPause = 15 * 60_000L,
                    state = TimerState.PAUSED,
                    type = TimerType.FOCUS,
                ),
            )
        val spec =
            LiveTimerNotificationSpec.build(
                data = data,
                sdkInt = 36,
                nowSystemMs = 1_764_920_000_000L,
                nowElapsedMs = 10_000L,
            )
        assertTrue(spec.requestPromotedOngoing)
        assertFalse(spec.usesChronometer)
        assertFalse(spec.showWhen)
        assertEquals("15:00", spec.shortCriticalText)
    }
}
