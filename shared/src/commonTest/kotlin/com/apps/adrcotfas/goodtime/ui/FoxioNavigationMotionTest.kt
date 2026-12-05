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
package com.apps.adrcotfas.goodtime.ui

import com.apps.adrcotfas.goodtime.main.BlockDest
import com.apps.adrcotfas.goodtime.main.FoxioNavTab
import com.apps.adrcotfas.goodtime.main.MainDest
import com.apps.adrcotfas.goodtime.main.StatsDest
import com.apps.adrcotfas.goodtime.main.route
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FoxioNavigationMotionTest {
    @Test
    fun resolves_known_bottom_nav_tab_routes_and_ignores_subscreens() {
        assertEquals(FoxioNavTab.HOME, FoxioNavTransitionPolicy.resolveTabForRoute(MainDest.route))
        assertEquals(FoxioNavTab.REPORT, FoxioNavTransitionPolicy.resolveTabForRoute(StatsDest.route))
        assertEquals(FoxioNavTab.BLOCK, FoxioNavTransitionPolicy.resolveTabForRoute(BlockDest.route))
        assertNull(FoxioNavTransitionPolicy.resolveTabForRoute("com.apps.adrcotfas.goodtime.main.SettingsDest"))
        assertNull(FoxioNavTransitionPolicy.resolveTabForRoute(null))
    }

    @Test
    fun tab_direction_matches_horizontal_tab_order_in_both_directions() {
        assertEquals(1, FoxioNavTransitionPolicy.tabDirection(MainDest.route, StatsDest.route))
        assertEquals(1, FoxioNavTransitionPolicy.tabDirection(StatsDest.route, BlockDest.route))
        assertEquals(1, FoxioNavTransitionPolicy.tabDirection(MainDest.route, BlockDest.route))

        assertEquals(-1, FoxioNavTransitionPolicy.tabDirection(BlockDest.route, StatsDest.route))
        assertEquals(-1, FoxioNavTransitionPolicy.tabDirection(StatsDest.route, MainDest.route))
        assertEquals(-1, FoxioNavTransitionPolicy.tabDirection(BlockDest.route, MainDest.route))

        assertNull(FoxioNavTransitionPolicy.tabDirection(MainDest.route, MainDest.route))
        assertNull(FoxioNavTransitionPolicy.tabDirection(MainDest.route, "SettingsDest"))
        assertNull(FoxioNavTransitionPolicy.tabDirection("SettingsDest", MainDest.route))
    }

    @Test
    fun predictive_back_swipe_direction_tracks_swipe_edge() {
        // 0 = EDGE_LEFT (dragging rightward -> screen exits right +1)
        assertEquals(1, FoxioNavTransitionPolicy.predictiveSwipeDirection(swipeEdge = 0))
        // 1 = EDGE_RIGHT (dragging leftward -> screen exits left -1)
        assertEquals(-1, FoxioNavTransitionPolicy.predictiveSwipeDirection(swipeEdge = 1))
    }

    @Test
    fun delays_fullscreen_bar_hiding_only_when_returning_to_home_from_subscreen() {
        assertTrue(
            FoxioNavTransitionPolicy.shouldDelayFullscreenRestore(
                wasMainScreen = false,
                isMainScreen = true,
                fullscreenEnabled = true,
            ),
        )
        assertFalse(
            FoxioNavTransitionPolicy.shouldDelayFullscreenRestore(
                wasMainScreen = true,
                isMainScreen = true,
                fullscreenEnabled = true,
            ),
        )
        assertFalse(
            FoxioNavTransitionPolicy.shouldDelayFullscreenRestore(
                wasMainScreen = false,
                isMainScreen = false,
                fullscreenEnabled = true,
            ),
        )
        assertFalse(
            FoxioNavTransitionPolicy.shouldDelayFullscreenRestore(
                wasMainScreen = false,
                isMainScreen = true,
                fullscreenEnabled = false,
            ),
        )
    }
}
