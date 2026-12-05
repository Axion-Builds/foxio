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

import com.apps.adrcotfas.goodtime.bl.TimerState
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import kotlin.test.Test
import kotlin.test.assertEquals

class BlockerPolicyTest {
    private val defaultSettings =
        FoxioBlockerSettings(
            distractingPackages = setOf("com.instagram.android", "com.twitter.android"),
            blockInstagramReels = true,
            blockYouTubeShorts = true,
            antiTamperSettingsGuard = true,
            keepLockedOnPause = true,
            unlockRegularAppsOnBreak = true,
        )

    @Test
    fun `running focus blocks distracting apps and protects settings`() {
        assertEquals(
            BlockDecision.BLOCK_APP,
            BlockerPolicy.evaluateApp(
                packageName = "com.instagram.android",
                timerState = TimerState.RUNNING,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
        assertEquals(
            BlockDecision.ALLOWED,
            BlockerPolicy.evaluateApp(
                packageName = "org.wikipedia",
                timerState = TimerState.RUNNING,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
    }

    @Test
    fun `paused focus keeps blocked apps locked and cannot be bypassed by pausing`() {
        assertEquals(
            BlockDecision.BLOCK_APP,
            BlockerPolicy.evaluateApp(
                packageName = "com.instagram.android",
                timerState = TimerState.PAUSED,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
    }

    @Test
    fun `break unlocks regular blocked apps while keeping shorts shield controlled by toggle`() {
        assertEquals(
            BlockDecision.ALLOWED,
            BlockerPolicy.evaluateApp(
                packageName = "com.instagram.android",
                timerState = TimerState.RUNNING,
                timerType = TimerType.BREAK,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
        assertEquals(
            BlockDecision.BLOCK_SHORTS_REELS,
            BlockerPolicy.evaluateShortFormSurface(
                packageName = "com.instagram.android",
                isShortFormUiVisible = true,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
    }

    @Test
    fun `active token pass unlocks both distracting apps and shorts reels`() {
        assertEquals(
            BlockDecision.ALLOWED,
            BlockerPolicy.evaluateApp(
                packageName = "com.instagram.android",
                timerState = TimerState.RUNNING,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 120_000L,
                settings = defaultSettings,
            ),
        )
        assertEquals(
            BlockDecision.ALLOWED,
            BlockerPolicy.evaluateShortFormSurface(
                packageName = "com.instagram.android",
                isShortFormUiVisible = true,
                unlockPassRemainingMs = 120_000L,
                settings = defaultSettings,
            ),
        )
    }

    @Test
    fun `settings tamper guard blocks disabling Foxio during active or paused focus`() {
        assertEquals(
            BlockDecision.BLOCK_SETTINGS_TAMPER,
            BlockerPolicy.evaluateSettingsScreen(
                screenText = "Foxio Force stop Uninstall Accessibility",
                timerState = TimerState.PAUSED,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
        assertEquals(
            BlockDecision.BLOCK_SETTINGS_TAMPER,
            BlockerPolicy.evaluateSettingsScreen(
                screenText = "Foxio Use Foxio Stop service Clear data",
                timerState = TimerState.RUNNING,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
        assertEquals(
            BlockDecision.ALLOWED,
            BlockerPolicy.evaluateSettingsScreen(
                screenText = "Wi-Fi Network & internet",
                timerState = TimerState.RUNNING,
                timerType = TimerType.FOCUS,
                unlockPassRemainingMs = 0L,
                settings = defaultSettings,
            ),
        )
    }
}
