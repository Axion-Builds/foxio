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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.data.foxio.DailyAppUsageEntity
import com.apps.adrcotfas.goodtime.data.model.Label
import com.apps.adrcotfas.goodtime.data.model.Session
import com.apps.adrcotfas.goodtime.platform.AppScreenTimeInfo
import com.apps.adrcotfas.goodtime.ui.FoxioAppIcon
import com.apps.adrcotfas.goodtime.ui.FoxioGroupedCard
import com.apps.adrcotfas.goodtime.ui.FoxioRow
import com.apps.adrcotfas.goodtime.ui.FoxioSegmentedControl
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.time.Instant

enum class FoxioReportRange(
    val label: String,
    val days: Int,
) {
    TODAY("Today", 1),
    SEVEN_DAYS("7D", 7),
    THIRTY_DAYS("30D", 30),
}

data class SubjectStudySummary(
    val labelName: String,
    val focusedMinutes: Int,
    val sessionCount: Int,
    val percent: Int,
)

data class WastedAppSummary(
    val packageName: String,
    val appName: String,
    val wastedMinutes: Int,
    val blockedCount: Int,
)

data class DailyFocusWasteBar(
    val dayLabel: String,
    val focusedMinutes: Int,
    val wastedMinutes: Int,
)

data class FoxioReportSummary(
    val totalFocusedMinutes: Int,
    val totalWastedMinutes: Int,
    val totalBlockedCount: Int,
    val goalPercent: Int,
    val chartBars: List<DailyFocusWasteBar>,
    val subjectBreakdowns: List<SubjectStudySummary>,
    val wastedApps: List<WastedAppSummary>,
)

object FoxioReportAggregator {
    fun aggregate(
        range: FoxioReportRange,
        today: LocalDate,
        sessions: List<Session>,
        usages: List<DailyAppUsageEntity>,
        dailyGoalMinutes: Int,
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): FoxioReportSummary {
        val startDate = today.minus(DatePeriod(days = range.days - 1))
        val filteredSessions =
            sessions.filter { session ->
                if (session.isArchived || !session.isWork) return@filter false
                val sessionDate = Instant.fromEpochMilliseconds(session.timestamp).toLocalDateTime(timeZone).date
                sessionDate >= startDate && sessionDate <= today
            }
        val filteredUsages =
            usages.filter { usage ->
                val date = runCatching { LocalDate.parse(usage.dateIso) }.getOrNull() ?: return@filter false
                date >= startDate && date <= today
            }

        val totalFocused = filteredSessions.sumOf { it.duration.toInt() }
        val totalWasted = filteredUsages.sumOf { it.wastedMinutes }
        val totalBlocked = filteredUsages.sumOf { it.blockedCount }
        val targetTotal = (dailyGoalMinutes * range.days).coerceAtLeast(1)
        val goalPercent = ((totalFocused * 100f) / targetTotal).roundToInt().coerceIn(0, 100)

        val subjectBreakdowns =
            filteredSessions
                .groupBy { if (it.label == Label.DEFAULT_LABEL_NAME) "Focus" else it.label }
                .map { (name, items) ->
                    val mins = items.sumOf { it.duration.toInt() }
                    val pct = if (totalFocused > 0) ((mins * 100f) / totalFocused).roundToInt() else 0
                    SubjectStudySummary(
                        labelName = name,
                        focusedMinutes = mins,
                        sessionCount = items.size,
                        percent = pct,
                    )
                }.sortedByDescending { it.focusedMinutes }

        val wastedApps =
            filteredUsages
                .groupBy { it.packageName }
                .map { (pkg, entries) ->
                    WastedAppSummary(
                        packageName = pkg,
                        appName = entries.firstOrNull { it.appName.isNotBlank() }?.appName ?: pkg,
                        wastedMinutes = entries.sumOf { it.wastedMinutes },
                        blockedCount = entries.sumOf { it.blockedCount },
                    )
                }.sortedByDescending { it.wastedMinutes }

        val chartBarCount = if (range == FoxioReportRange.THIRTY_DAYS) 30 else 7
        val chartBars =
            (chartBarCount - 1 downTo 0).map { offset ->
                val day = today.minus(DatePeriod(days = offset))
                val dayIso = day.toString()
                val dayFocus =
                    sessions
                        .filter { !it.isArchived && it.isWork }
                        .filter { Instant.fromEpochMilliseconds(it.timestamp).toLocalDateTime(timeZone).date == day }
                        .sumOf { it.duration.toInt() }
                val dayWaste = usages.filter { it.dateIso == dayIso }.sumOf { it.wastedMinutes }
                val letter =
                    if (chartBarCount == 30) {
                        if (offset % 5 == 0) "${day.dayOfMonth}" else ""
                    } else {
                        day.dayOfWeek.name.first().toString()
                    }
                DailyFocusWasteBar(letter, dayFocus, dayWaste)
            }

        return FoxioReportSummary(
            totalFocusedMinutes = totalFocused,
            totalWastedMinutes = totalWasted,
            totalBlockedCount = totalBlocked,
            goalPercent = goalPercent,
            chartBars = chartBars,
            subjectBreakdowns = subjectBreakdowns,
            wastedApps = wastedApps,
        )
    }
}

private val subjectPaletteColors =
    listOf(
        Color(0xFF60A5FA),
        Color(0xFF34D399),
        Color(0xFFFBBF24),
        Color(0xFFA78BFA),
        Color(0xFF38BDF8),
    )

@Composable
fun FoxioReportTab(
    summary: FoxioReportSummary,
    range: FoxioReportRange,
    streakDays: Int,
    hasUsageAccess: Boolean,
    onSelectRange: (FoxioReportRange) -> Unit,
    onRequestUsageAccess: () -> Unit,
    modifier: Modifier = Modifier,
    screenTimeApps: List<AppScreenTimeInfo> = emptyList(),
    selectedScreenTimeDayOffset: Int? = 0,
    onSelectScreenTimeDay: (Int?) -> Unit = {},
) {
    val palette = LocalFoxioPalette.current
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FoxioSegmentedControl(
                    options = FoxioReportRange.entries.map { it to it.label },
                    selected = range,
                    onSelect = onSelectRange,
                )
                Text(
                    text = "Goal ${summary.goalPercent}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.muted,
                )
            }
        }

        item {
            ScreenTimeCard(
                apps = screenTimeApps,
                range = range,
                selectedDayOffset = selectedScreenTimeDayOffset,
                onSelectDayOffset = onSelectScreenTimeDay,
                hasUsageAccess = hasUsageAccess,
                onRequestUsageAccess = onRequestUsageAccess,
            )
        }

        item {
            FocusVsWastedHero(
                focusedMin = summary.totalFocusedMinutes,
                wastedMin = summary.totalWastedMinutes,
                streakDays = streakDays,
                blockedCount = summary.totalBlockedCount,
            )
        }

        item {
            FocusWastedBarChartCard(
                title = if (range == FoxioReportRange.TODAY) "Today vs week" else "Last ${range.days} days",
                bars = summary.chartBars,
            )
        }

        // Studied by subject directly after the graph
        item {
            FoxioGroupedCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Studied by subject", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.foreground)
                    Text(
                        "${summary.subjectBreakdowns.size} subjects · ${formatMinutesCompact(summary.totalFocusedMinutes)}",
                        fontSize = 12.sp,
                        color = palette.muted,
                    )
                }
                if (summary.subjectBreakdowns.isEmpty()) {
                    FoxioRow(
                        title = "No study sessions yet",
                        subtitle = "Complete a focus timer to see time per tag",
                        showDivider = false,
                    )
                } else {
                    summary.subjectBreakdowns.forEachIndexed { idx, item ->
                        val color = subjectPaletteColors[idx % subjectPaletteColors.size]
                        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(color))
                                    Column {
                                        Text(item.labelName, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = palette.foreground)
                                        Text(
                                            "${item.sessionCount} ${if (item.sessionCount == 1) "session" else "sessions"} · ${item.percent}% of focus",
                                            fontSize = 12.sp,
                                            color = palette.muted,
                                        )
                                    }
                                }
                                Text(
                                    text = formatMinutesCompact(item.focusedMinutes),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.foreground,
                                )
                            }
                            Spacer(Modifier.height(7.dp))
                            Box(
                                modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.surfaceElevated),
                            ) {
                                Box(
                                    modifier =
                                    Modifier
                                        .fillMaxWidth((item.percent / 100f).coerceIn(0.02f, 1f))
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(color),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Wasted by app below Studied by subject
        item {
            FoxioGroupedCard {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Wasted by app", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.foreground)
                    Text("${formatMinutesCompact(summary.totalWastedMinutes)} total", fontSize = 12.sp, color = palette.muted)
                }
                if (!hasUsageAccess) {
                    FoxioRow(
                        title = "Enable Usage Access",
                        subtitle = "Track full-day wasted time excluding Focus lectures",
                        valueText = "Grant ›",
                        valueColor = palette.accentBreak,
                        showDivider = summary.wastedApps.isNotEmpty(),
                        onClick = onRequestUsageAccess,
                    )
                }
                if (summary.wastedApps.isEmpty()) {
                    FoxioRow(
                        title = "Zero distractions recorded",
                        subtitle = "Distracting app time appears here",
                        showDivider = false,
                    )
                } else {
                    summary.wastedApps.forEachIndexed { idx, app ->
                        FoxioRow(
                            title = app.appName,
                            subtitle = if (app.blockedCount > 0) "Blocked ${app.blockedCount} times" else "Tracked usage",
                            valueText = formatMinutesCompact(app.wastedMinutes),
                            valueColor = palette.foreground,
                            showDivider = idx != summary.wastedApps.lastIndex,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusVsWastedHero(
    focusedMin: Int,
    wastedMin: Int,
    streakDays: Int,
    blockedCount: Int,
) {
    val palette = LocalFoxioPalette.current
    val total = max(1, focusedMin + wastedMin)
    val focusFraction = (focusedMin.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("Focused", fontSize = 16.sp, color = palette.foreground, fontWeight = FontWeight.SemiBold)
                Text(formatMinutesCompact(focusedMin), fontSize = 31.sp, fontWeight = FontWeight.SemiBold, color = palette.foreground)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Wasted", fontSize = 16.sp, color = palette.foreground, fontWeight = FontWeight.SemiBold)
                Text(formatMinutesCompact(wastedMin), fontSize = 31.sp, fontWeight = FontWeight.SemiBold, color = palette.accentWasted)
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            if (focusFraction > 0f) {
                Box(modifier = Modifier.weight(max(0.05f, focusFraction)).height(6.dp).clip(CircleShape).background(palette.foreground))
            }
            val wasteFraction = 1f - focusFraction
            if (wasteFraction > 0f || focusedMin == 0) {
                Box(modifier = Modifier.weight(max(0.05f, wasteFraction)).height(6.dp).clip(CircleShape).background(palette.accentWasted.copy(alpha = 0.85f)))
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$streakDays-day streak", fontSize = 12.sp, color = palette.muted)
            Text("$blockedCount distractions blocked", fontSize = 12.sp, color = palette.muted)
        }
    }
}

@Composable
private fun ScreenTimeCard(
    apps: List<AppScreenTimeInfo>,
    range: FoxioReportRange,
    selectedDayOffset: Int?,
    onSelectDayOffset: (Int?) -> Unit,
    hasUsageAccess: Boolean,
    onRequestUsageAccess: () -> Unit,
) {
    val palette = LocalFoxioPalette.current
    var expanded by remember { mutableStateOf(false) }
    val totalMinutes = apps.sumOf { it.minutes }
    val topMinutes = max(1, apps.maxOfOrNull { it.minutes } ?: 1)
    val visibleApps = if (expanded) apps else apps.take(5)

    val dayOptions: List<Pair<Int?, String>> =
        buildList {
            if (range != FoxioReportRange.TODAY) {
                add(null to "All ${range.label}")
            }
            add(0 to "Today")
            add(1 to "Yesterday")
            for (d in 2..6) {
                add(d to "${d}d ago")
            }
        }

    FoxioGroupedCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text("Screen Time", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.foreground)
                Text(
                    text = if (hasUsageAccess) "${formatMinutesCompact(totalMinutes)} total" else "Permission needed",
                    fontSize = 12.sp,
                    color = palette.muted,
                )
            }
            if (hasUsageAccess && apps.size > 5) {
                Text(
                    text = if (expanded) "Show less" else "Show all (${apps.size})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.foreground,
                    modifier =
                    Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceElevated)
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                )
            }
        }
        if (hasUsageAccess) {
            Row(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                dayOptions.forEach { (offset, label) ->
                    val isSelected = selectedDayOffset == offset
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) palette.background else palette.muted,
                        modifier =
                        Modifier
                            .clip(CircleShape)
                            .background(if (isSelected) palette.foreground else palette.surfaceElevated)
                            .clickable { onSelectDayOffset(offset) }
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
        if (!hasUsageAccess) {
            FoxioRow(
                title = "Enable Usage Access",
                subtitle = "See per-app screen time with app icons",
                valueText = "Grant ›",
                valueColor = palette.accentBreak,
                showDivider = false,
                onClick = onRequestUsageAccess,
            )
        } else if (apps.isEmpty()) {
            FoxioRow(
                title = "No app screen time recorded",
                subtitle = "Try another day or check Usage Access",
                showDivider = false,
            )
        } else {
            visibleApps.forEach { app ->
                val fraction = (app.minutes.toFloat() / topMinutes.toFloat()).coerceIn(0.03f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FoxioAppIcon(
                        packageName = app.packageName,
                        contentDescription = app.appName,
                        modifier = Modifier.size(32.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = app.appName,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.foreground,
                                maxLines = 1,
                            )
                            Text(
                                text = formatMinutesCompact(app.minutes),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.foreground,
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(palette.surfaceElevated),
                        ) {
                            Box(
                                modifier =
                                Modifier
                                    .fillMaxWidth(fraction)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(palette.foreground.copy(alpha = 0.78f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusWastedBarChartCard(
    title: String,
    bars: List<DailyFocusWasteBar>,
) {
    val palette = LocalFoxioPalette.current
    val maxVal = max(1, bars.maxOfOrNull { max(it.focusedMinutes, it.wastedMinutes) } ?: 1)
    val midVal = maxVal / 2
    Column(
        modifier =
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(palette.surface)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = palette.foreground)
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.foreground))
                    Text("Focus", fontSize = 11.sp, color = palette.muted)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.accentWasted.copy(alpha = 0.85f)))
                    Text("Wasted", fontSize = 11.sp, color = palette.muted)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth().height(148.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.padding(end = 8.dp).height(148.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
            ) {
                Text(formatMinutesCompact(maxVal), fontSize = 10.sp, color = palette.muted)
                Text(formatMinutesCompact(midVal), fontSize = 10.sp, color = palette.muted)
                Text("0m", fontSize = 10.sp, color = palette.muted)
            }
            Canvas(modifier = Modifier.weight(1f).height(148.dp)) {
                val guideColor = palette.hairline.copy(alpha = 0.55f)
                listOf(0f, 0.5f, 1f).forEach { ratio ->
                    val y = size.height * ratio
                    drawLine(
                        color = guideColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.75.dp.toPx(),
                    )
                }
                val colWidth = size.width / bars.size.coerceAtLeast(1)
                val barWidth = (colWidth * 0.30f).coerceIn(2.5.dp.toPx(), 12.dp.toPx())
                val gap = (barWidth * 0.35f).coerceIn(1.dp.toPx(), 3.5.dp.toPx())
                val radius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                bars.forEachIndexed { idx, bar ->
                    val center = colWidth * idx + colWidth / 2f
                    val focusH = (bar.focusedMinutes.toFloat() / maxVal.toFloat()) * size.height
                    val wasteH = (bar.wastedMinutes.toFloat() / maxVal.toFloat()) * size.height
                    if (focusH > 0f) {
                        drawRoundRect(
                            color = palette.foreground,
                            topLeft = Offset(center - barWidth - gap / 2f, size.height - focusH),
                            size = Size(barWidth, focusH),
                            cornerRadius = radius,
                        )
                    }
                    if (wasteH > 0f) {
                        drawRoundRect(
                            color = palette.accentWasted.copy(alpha = 0.82f),
                            topLeft = Offset(center + gap / 2f, size.height - wasteH),
                            size = Size(barWidth, wasteH),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceAround,
        ) {
            bars.forEach { bar ->
                Text(bar.dayLabel, fontSize = 11.sp, color = palette.muted)
            }
        }
    }
}

fun formatMinutesCompact(totalMinutes: Int): String {
    val safe = totalMinutes.coerceAtLeast(0)
    val h = safe / 60
    val m = safe % 60
    return if (h > 0) "${h}h ${m.toString().padStart(2, '0')}m" else "${m}m"
}
