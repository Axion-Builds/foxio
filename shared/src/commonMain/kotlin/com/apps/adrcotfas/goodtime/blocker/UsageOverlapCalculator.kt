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

import kotlin.math.max
import kotlin.math.min

data class TimeInterval(
    val startMs: Long,
    val endMs: Long,
)

object UsageOverlapCalculator {
    fun wastedMsExcludingFocus(
        appForegroundMsFromStats: Long,
        appIntervals: List<TimeInterval>,
        focusIntervals: List<TimeInterval>,
        excludeFocusOverlap: Boolean,
    ): Long {
        val baseTotal = appForegroundMsFromStats.coerceAtLeast(0L)
        if (!excludeFocusOverlap || appIntervals.isEmpty() || focusIntervals.isEmpty()) {
            return baseTotal
        }
        val mergedFocus = mergeIntervals(focusIntervals)
        var overlapMs = 0L
        var sumIntervalsMs = 0L
        for (app in appIntervals) {
            if (app.endMs <= app.startMs) continue
            sumIntervalsMs += (app.endMs - app.startMs)
            for (focus in mergedFocus) {
                val overlapStart = max(app.startMs, focus.startMs)
                val overlapEnd = min(app.endMs, focus.endMs)
                if (overlapEnd > overlapStart) {
                    overlapMs += (overlapEnd - overlapStart)
                }
            }
        }
        val effectiveBase = if (baseTotal > 0L) baseTotal else sumIntervalsMs
        return (effectiveBase - overlapMs).coerceAtLeast(0L)
    }

    private fun mergeIntervals(intervals: List<TimeInterval>): List<TimeInterval> {
        val valid = intervals.filter { it.endMs > it.startMs }.sortedBy { it.startMs }
        if (valid.isEmpty()) return emptyList()
        val result = ArrayList<TimeInterval>(valid.size)
        var cur = valid.first()
        for (i in 1 until valid.size) {
            val next = valid[i]
            if (next.startMs <= cur.endMs) {
                cur = cur.copy(endMs = max(cur.endMs, next.endMs))
            } else {
                result.add(cur)
                cur = next
            }
        }
        result.add(cur)
        return result
    }
}
