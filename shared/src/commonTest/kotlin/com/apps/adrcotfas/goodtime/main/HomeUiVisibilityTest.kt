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
package com.apps.adrcotfas.goodtime.main

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomeUiVisibilityTest {
    @Test
    fun `running timer hides corners and bottom nav and shows only tag label`() {
        val state =
            HomeChromePolicy.resolve(
                isActive = true,
                isPaused = false,
                isBreak = false,
                activeTagName = "Science",
                barHiddenByTap = false,
            )
        assertFalse(state.showCorners)
        assertFalse(state.showBottomNav)
        assertTrue(state.showTagAboveClock)
        assertEquals("Science", state.aboveClockLabel)
        assertFalse(state.showStreakCount)
        assertTrue(state.dialControlEnabled)
        assertFalse(state.longPressOpensSettings)
    }

    @Test
    fun `paused timer restores corners and bottom nav while keeping dial controls enabled`() {
        val state =
            HomeChromePolicy.resolve(
                isActive = true,
                isPaused = true,
                isBreak = false,
                activeTagName = "Science",
                barHiddenByTap = false,
            )
        assertTrue(state.showCorners)
        assertTrue(state.showBottomNav)
        assertTrue(state.showTagAboveClock)
        assertTrue(state.dialControlEnabled)
        assertFalse(state.showStreakCount)
    }

    @Test
    fun `idle timer shows corners, honors tap-hidden bottom bar, and disables dial control`() {
        val visibleNav =
            HomeChromePolicy.resolve(
                isActive = false,
                isPaused = false,
                isBreak = false,
                activeTagName = "Coding",
                barHiddenByTap = false,
            )
        assertTrue(visibleNav.showCorners)
        assertTrue(visibleNav.showBottomNav)
        assertFalse(visibleNav.showTagAboveClock)
        assertFalse(visibleNav.dialControlEnabled)

        val hiddenNav =
            HomeChromePolicy.resolve(
                isActive = false,
                isPaused = false,
                isBreak = false,
                activeTagName = "Coding",
                barHiddenByTap = true,
            )
        assertFalse(hiddenNav.showBottomNav)
        assertFalse(hiddenNav.showCorners)
    }

    @Test
    fun `break timer displays Break label above clock`() {
        val breakState =
            HomeChromePolicy.resolve(
                isActive = true,
                isPaused = false,
                isBreak = true,
                activeTagName = "Science",
                barHiddenByTap = false,
            )
        assertEquals("Break", breakState.aboveClockLabel)
    }
}
