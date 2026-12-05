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

/**
 * Pure monotonic Focus Token math immune to wall-clock adjustments.
 * Pass validity always compares monotonic [elapsedRealtime] millisecond timestamps.
 */
object FocusTokenCalculator {
    data class TokenAccumulationResult(
        val balance: Int,
        val remainderSec: Long,
    )

    data class TokenSpendResult(
        val granted: Boolean,
        val newBalance: Int,
        val unlockStartedElapsedMs: Long,
        val unlockDurationMs: Long,
    )

    fun accumulateFocusSeconds(
        balance: Int,
        remainderSec: Long,
        addedFocusSec: Long,
        earnThresholdSec: Long,
    ): TokenAccumulationResult {
        if (addedFocusSec <= 0L || earnThresholdSec <= 0L) {
            return TokenAccumulationResult(
                balance = balance.coerceAtLeast(0),
                remainderSec = remainderSec.coerceAtLeast(0L),
            )
        }
        val safeRemainder = remainderSec.coerceAtLeast(0L)
        val total = safeRemainder + addedFocusSec
        val earned = (total / earnThresholdSec).toInt()
        val nextRemainder = total % earnThresholdSec
        return TokenAccumulationResult(
            balance = (balance.coerceAtLeast(0) + earned),
            remainderSec = nextRemainder,
        )
    }

    fun spendToken(
        balance: Int,
        nowElapsedMs: Long,
        passDurationMs: Long,
    ): TokenSpendResult {
        if (balance <= 0 || passDurationMs <= 0L || nowElapsedMs < 0L) {
            return TokenSpendResult(
                granted = false,
                newBalance = balance.coerceAtLeast(0),
                unlockStartedElapsedMs = 0L,
                unlockDurationMs = 0L,
            )
        }
        return TokenSpendResult(
            granted = true,
            newBalance = balance - 1,
            unlockStartedElapsedMs = nowElapsedMs,
            unlockDurationMs = passDurationMs,
        )
    }

    /**
     * Returns remaining milliseconds for an active Token pass.
     * If [nowElapsedMs] < [unlockStartedElapsedMs] (e.g., device rebooted), the pass expires immediately.
     */
    fun unlockRemainingMs(
        unlockStartedElapsedMs: Long,
        nowElapsedMs: Long,
        passDurationMs: Long,
    ): Long {
        if (unlockStartedElapsedMs <= 0L || passDurationMs <= 0L) return 0L
        if (nowElapsedMs < unlockStartedElapsedMs) return 0L
        val elapsedSinceStart = nowElapsedMs - unlockStartedElapsedMs
        return (passDurationMs - elapsedSinceStart).coerceAtLeast(0L)
    }
}
