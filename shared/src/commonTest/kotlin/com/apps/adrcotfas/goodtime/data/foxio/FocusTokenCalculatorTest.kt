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
package com.apps.adrcotfas.goodtime.data.foxio

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FocusTokenCalculatorTest {
    @Test
    fun `accumulating focus across multiple sessions grants 1 token per threshold`() {
        val earnThresholdSec = 3600L // 60 minutes = 1 token
        val afterFirst =
            FocusTokenCalculator.accumulateFocusSeconds(
                balance = 0,
                remainderSec = 0L,
                addedFocusSec = 1800L, // 30m
                earnThresholdSec = earnThresholdSec,
            )
        assertEquals(0, afterFirst.balance)
        assertEquals(1800L, afterFirst.remainderSec)

        val afterSecond =
            FocusTokenCalculator.accumulateFocusSeconds(
                balance = afterFirst.balance,
                remainderSec = afterFirst.remainderSec,
                addedFocusSec = 1900L, // 31m 40s
                earnThresholdSec = earnThresholdSec,
            )
        assertEquals(1, afterSecond.balance)
        assertEquals(100L, afterSecond.remainderSec)
    }

    @Test
    fun `negative or zero focus delta is ignored safely`() {
        val state =
            FocusTokenCalculator.accumulateFocusSeconds(
                balance = 2,
                remainderSec = 900L,
                addedFocusSec = -500L,
                earnThresholdSec = 3600L,
            )
        assertEquals(2, state.balance)
        assertEquals(900L, state.remainderSec)
    }

    @Test
    fun `spending token decrements balance and locks pass to monotonic elapsedRealtime`() {
        val spent =
            FocusTokenCalculator.spendToken(
                balance = 2,
                nowElapsedMs = 10_000L,
                passDurationMs = 300_000L,
            )
        assertTrue(spent.granted)
        assertEquals(1, spent.newBalance)
        assertEquals(10_000L, spent.unlockStartedElapsedMs)

        val emptySpend =
            FocusTokenCalculator.spendToken(
                balance = 0,
                nowElapsedMs = 10_000L,
                passDurationMs = 300_000L,
            )
        assertFalse(emptySpend.granted)
        assertEquals(0, emptySpend.newBalance)
    }

    @Test
    fun `unlockRemainingMs uses monotonic elapsedRealtime and handles device reboot safely`() {
        val remaining =
            FocusTokenCalculator.unlockRemainingMs(
                unlockStartedElapsedMs = 50_000L,
                nowElapsedMs = 110_000L, // +60s
                passDurationMs = 300_000L, // 5m
            )
        assertEquals(240_000L, remaining)

        // After full duration expires
        assertEquals(
            0L,
            FocusTokenCalculator.unlockRemainingMs(
                unlockStartedElapsedMs = 50_000L,
                nowElapsedMs = 400_000L,
                passDurationMs = 300_000L,
            ),
        )

        // If elapsedRealtime < unlockStartedElapsedMs (device rebooted), expire cleanly instead of infinite unlock
        assertEquals(
            0L,
            FocusTokenCalculator.unlockRemainingMs(
                unlockStartedElapsedMs = 50_000L,
                nowElapsedMs = 1_200L,
                passDurationMs = 300_000L,
            ),
        )
    }

    @Test
    fun `settings decode safely with unknown JSON keys and missing fields`() {
        val json = Json { ignoreUnknownKeys = true }
        val decodedAppearance =
            json.decodeFromString<FoxioAppearanceSettings>(
                """{"clockStyle":"RING","futureSetting":42,"font":"JETBRAINS_MONO"}""",
            )
        assertEquals(FoxioClockStyle.RING, decodedAppearance.clockStyle)
        assertEquals(FoxioFont.JETBRAINS_MONO, decodedAppearance.font)
        assertEquals(FoxioBackgroundPreset.CARBON, decodedAppearance.background)

        val decodedBlocker =
            json.decodeFromString<FoxioBlockerSettings>(
                """{"blockInstagramReels":true,"unknownFlag":"ignored"}""",
            )
        assertTrue(decodedBlocker.blockInstagramReels)
        assertEquals(60, decodedBlocker.minutesPerToken)
        assertEquals(5, decodedBlocker.unlockMinutesPerToken)
    }
}
