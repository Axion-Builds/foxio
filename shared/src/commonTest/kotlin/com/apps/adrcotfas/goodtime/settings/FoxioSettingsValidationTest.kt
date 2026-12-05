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

import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FoxioSettingsValidationTest {
    @Test
    fun `blocker bounds clamp token earn unlock and daily goal strictly`() {
        val raw =
            FoxioBlockerSettings(
                minutesPerToken = 2,
                unlockMinutesPerToken = 99,
                dailyFocusGoalMinutes = 5,
            )
        val clamped = FoxioSettingsRules.clampBlocker(raw)
        assertEquals(10, clamped.minutesPerToken)
        assertEquals(30, clamped.unlockMinutesPerToken)
        assertEquals(15, clamped.dailyFocusGoalMinutes)

        val upper =
            FoxioBlockerSettings(
                minutesPerToken = 999,
                unlockMinutesPerToken = -5,
                dailyFocusGoalMinutes = 2000,
            )
        val clampedUpper = FoxioSettingsRules.clampBlocker(upper)
        assertEquals(240, clampedUpper.minutesPerToken)
        assertEquals(1, clampedUpper.unlockMinutesPerToken)
        assertEquals(720, clampedUpper.dailyFocusGoalMinutes)
    }

    @Test
    fun `onboarding distracting selection normalizes blank package names`() {
        val selected =
            FoxioSettingsRules.normalizeSelectedPackages(
                setOf("com.instagram.android", "", "  ", "com.google.android.youtube"),
            )
        assertEquals(2, selected.size)
        assertTrue("com.instagram.android" in selected)
        assertTrue("com.google.android.youtube" in selected)
    }
}
