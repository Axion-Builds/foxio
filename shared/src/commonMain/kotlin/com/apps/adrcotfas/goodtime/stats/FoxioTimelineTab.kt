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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.data.foxio.ShieldEventEntity
import com.apps.adrcotfas.goodtime.data.model.Label
import com.apps.adrcotfas.goodtime.data.model.Session
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

sealed interface TimelineRailItem {
    val timestampMs: Long

    data class SessionEntry(val session: Session) : TimelineRailItem {
        override val timestampMs: Long get() = session.timestamp
    }

    data class ShieldEntry(val event: ShieldEventEntity) : TimelineRailItem {
        override val timestampMs: Long get() = event.timestampMs
    }
}

@Composable
fun FoxioTimelineTab(
    sessions: List<Session>,
    shieldEvents: List<ShieldEventEntity>,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val palette = LocalFoxioPalette.current
    val tz = TimeZone.currentSystemDefault()

    val groupedByDay =
        (sessions.map { TimelineRailItem.SessionEntry(it) } + shieldEvents.map { TimelineRailItem.ShieldEntry(it) })
            .sortedByDescending { it.timestampMs }
            .groupBy { item -> Instant.fromEpochMilliseconds(item.timestampMs).toLocalDateTime(tz).date }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 92.dp),
    ) {
        if (groupedByDay.isEmpty()) {
            item {
                Text(
                    text = "No timeline activity yet. Completed sessions and shield blocks appear here.",
                    fontSize = 13.5.sp,
                    color = palette.muted,
                    modifier = Modifier.padding(top = 24.dp),
                )
            }
        }
        groupedByDay.entries.forEach { (date, items) ->
            val dayFocusedMin =
                items.filterIsInstance<TimelineRailItem.SessionEntry>()
                    .filter { it.session.isWork && !it.session.isArchived }
                    .sumOf { it.session.duration.toInt() }
            val dayBlockedCount = items.count { it is TimelineRailItem.ShieldEntry }

            item(key = "header_$date") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (date == today) "Today" else date.toString(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.foreground,
                    )
                    Text(
                        text = "${formatMinutesCompact(dayFocusedMin)} focused · $dayBlockedCount shielded",
                        fontSize = 12.sp,
                        color = palette.muted,
                    )
                }
            }

            items(items, key = { item ->
                when (item) {
                    is TimelineRailItem.SessionEntry -> "s_${item.session.id}_${item.timestampMs}"
                    is TimelineRailItem.ShieldEntry -> "e_${item.event.id}_${item.timestampMs}"
                }
            }) { entry ->
                val ldt = Instant.fromEpochMilliseconds(entry.timestampMs).toLocalDateTime(tz)
                val timeStr =
                    "${ldt.hour.toString().padStart(2, '0')}:${ldt.minute.toString().padStart(2, '0')}"

                val (dotColor, title, sub, trailing, trailingColor) =
                    when (entry) {
                        is TimelineRailItem.SessionEntry -> {
                            val s = entry.session
                            val lbl = if (s.label == Label.DEFAULT_LABEL_NAME) "Focus" else s.label
                            if (s.isWork) {
                                Quint(
                                    palette.foreground,
                                    lbl,
                                    timeStr,
                                    formatMinutesCompact(s.duration.toInt()),
                                    palette.foreground,
                                )
                            } else {
                                Quint(
                                    palette.accentBreak,
                                    "Break",
                                    timeStr,
                                    formatMinutesCompact(s.duration.toInt()),
                                    palette.accentBreak,
                                )
                            }
                        }

                        is TimelineRailItem.ShieldEntry -> {
                            val e = entry.event
                            Quint(
                                palette.accentWasted,
                                e.detail.ifBlank { e.appName },
                                timeStr,
                                "Shielded",
                                palette.accentWasted,
                            )
                        }
                    }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.foreground)
                        Text(sub, fontSize = 12.sp, color = palette.muted)
                    }
                    Text(trailing, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = trailingColor)
                }
                HorizontalDivider(thickness = 0.7.dp, color = palette.hairline)
            }
        }
    }
}

private data class Quint<A, B, C, D, E>(
    val a: A,
    val b: B,
    val c: C,
    val d: D,
    val e: E,
)
