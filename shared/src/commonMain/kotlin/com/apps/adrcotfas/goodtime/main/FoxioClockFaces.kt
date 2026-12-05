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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.bl.DomainLabel
import com.apps.adrcotfas.goodtime.bl.TimerType
import com.apps.adrcotfas.goodtime.data.foxio.FoxioAppearanceSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioClockStyle
import com.apps.adrcotfas.goodtime.main.dialcontrol.DialControlState
import com.apps.adrcotfas.goodtime.main.dialcontrol.DialRegion
import com.apps.adrcotfas.goodtime.ui.ClockDigitColors
import com.apps.adrcotfas.goodtime.ui.FoxioThemeResolver
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import com.apps.adrcotfas.goodtime.ui.foxioFontFamily
import kotlinx.coroutines.delay
import kotlin.math.min
import kotlin.time.Duration.Companion.milliseconds

@Immutable
data class HomeChromeState(
    val showCorners: Boolean,
    val showBottomNav: Boolean,
    val showTagAboveClock: Boolean,
    val aboveClockLabel: String,
    val showStreakCount: Boolean,
    val dialControlEnabled: Boolean,
    val longPressOpensSettings: Boolean,
)

object HomeChromePolicy {
    fun resolve(
        isActive: Boolean,
        isPaused: Boolean,
        isBreak: Boolean,
        activeTagName: String,
        barHiddenByTap: Boolean,
    ): HomeChromeState {
        val isRunning = isActive && !isPaused
        return HomeChromeState(
            showCorners = !isRunning && !barHiddenByTap,
            showBottomNav = !isRunning && !barHiddenByTap,
            showTagAboveClock = isActive,
            aboveClockLabel = if (isBreak) "Break" else activeTagName,
            showStreakCount = false,
            dialControlEnabled = isActive,
            longPressOpensSettings = false,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FoxioMainTimerView(
    modifier: Modifier,
    gestureModifier: Modifier,
    state: DialControlState<DialRegion>?,
    chromeState: HomeChromeState,
    timerUiState: TimerUiState,
    displayTime: () -> Long,
    appearance: FoxioAppearanceSettings,
    domainLabel: DomainLabel,
    onStart: () -> Unit,
    onToggle: () -> Unit,
) {
    val palette = LocalFoxioPalette.current
    val isBreak = timerUiState.timerType != TimerType.FOCUS
    val digitColors =
        remember(appearance, palette, isBreak) {
            FoxioThemeResolver.resolveClockDigitColors(
                appearance = appearance,
                palette = palette,
                isBreak = isBreak,
            )
        }
    val clockFont = foxioFontFamily(appearance.font, weight = 300)
    val pressScale by animateFloatAsState(
        targetValue = if (state?.isPressed == true) 0.96f else 1f,
        animationSpec = tween(durationMillis = 110),
        label = "clockPressScale",
    )

    val pauseAlpha = remember { Animatable(1f) }
    LaunchedEffect(timerUiState.isPaused) {
        if (timerUiState.isPaused) {
            delay(200.milliseconds)
            pauseAlpha.animateTo(
                targetValue = 0.34f,
                animationSpec =
                infiniteRepeatable(
                    animation = tween(950, easing = EaseInOut),
                    repeatMode = RepeatMode.Reverse,
                ),
            )
        } else {
            pauseAlpha.animateTo(1f, animationSpec = tween(200))
        }
    }

    val totalDurationMs =
        remember(timerUiState.timerType, domainLabel.profile) {
            when (timerUiState.timerType) {
                TimerType.FOCUS -> domainLabel.profile.workDuration * 60_000L
                TimerType.BREAK -> domainLabel.profile.breakDuration * 60_000L
                TimerType.LONG_BREAK -> domainLabel.profile.longBreakDuration * 60_000L
            }.coerceAtLeast(60_000L)
        }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.height(26.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.animation.AnimatedVisibility(
                visible = chromeState.showTagAboveClock,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(160)),
            ) {
                Text(
                    text = chromeState.aboveClockLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                    color = if (isBreak) digitColors.hour.copy(alpha = 0.85f) else palette.muted.copy(alpha = 0.72f),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier =
            Modifier
                .then(gestureModifier)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                    alpha = pauseAlpha.value
                }.combinedClickable(
                    indication = null,
                    interactionSource = null,
                    onClick = {
                        if (!timerUiState.isActive) {
                            onStart()
                        } else if (timerUiState.canPause) {
                            onToggle()
                        }
                    },
                    onLongClick = null,
                ),
            contentAlignment = Alignment.Center,
        ) {
            FoxioClockFaceRenderer(
                style = appearance.clockStyle,
                displayMillis = displayTime,
                totalDurationMillis = totalDurationMs,
                isCountdown = timerUiState.isCountdown,
                hideSeconds = appearance.hideSeconds,
                digitColors = digitColors,
                fontFamily = clockFont,
            )
        }

        Spacer(Modifier.height(26.dp))
    }
}

@Composable
private fun FoxioClockFaceRenderer(
    style: FoxioClockStyle,
    displayMillis: () -> Long,
    totalDurationMillis: Long,
    isCountdown: Boolean,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    fontFamily: FontFamily,
) {
    val palette = LocalFoxioPalette.current
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val isLandscape = maxWidth > maxHeight
        val minDim = min(maxWidth.value, maxHeight.value).coerceAtLeast(240f)
        val rawMillis = displayMillis()
        val parts = formatClockParts(rawMillis)

        when (style) {
            FoxioClockStyle.MINIMAL ->
                MinimalClockFace(
                    parts = parts,
                    hideSeconds = hideSeconds,
                    digitColors = digitColors,
                    fontFamily = fontFamily,
                    baseSizeSp = if (isLandscape) (minDim * 0.28f) else (minDim * 0.25f),
                )

            FoxioClockStyle.FLIP ->
                FlipClockFace(
                    parts = parts,
                    hideSeconds = hideSeconds,
                    digitColors = digitColors,
                    fontFamily = fontFamily,
                    surfaceColor = palette.surface,
                    hairline = palette.hairline,
                    tileSize = if (isLandscape) 92.dp else 104.dp,
                )

            FoxioClockStyle.RING -> {
                val progress =
                    if (isCountdown) {
                        (1f - (rawMillis.toFloat() / totalDurationMillis.toFloat())).coerceIn(0f, 1f)
                    } else {
                        ((rawMillis % 60_000L).toFloat() / 60_000f).coerceIn(0f, 1f)
                    }
                RingClockFace(
                    parts = parts,
                    progress = progress,
                    hideSeconds = hideSeconds,
                    digitColors = digitColors,
                    trackColor = palette.surfaceElevated,
                    fontFamily = fontFamily,
                    diameter = if (isLandscape) 216.dp else 256.dp,
                )
            }

            FoxioClockStyle.STACKED ->
                StackedClockFace(
                    parts = parts,
                    hideSeconds = hideSeconds,
                    digitColors = digitColors,
                    fontFamily = fontFamily,
                    isLandscape = isLandscape,
                    baseSizeSp = if (isLandscape) 84f else 98f,
                )

            FoxioClockStyle.MONO ->
                MonoClockFace(
                    parts = parts,
                    hideSeconds = hideSeconds,
                    digitColors = digitColors,
                    fontFamily = fontFamily,
                    baseSizeSp = if (isLandscape) 72f else 80f,
                )
        }
    }
}

private data class ClockParts(
    val primary: String,
    val secondary: String,
)

private fun formatClockParts(millis: Long): ClockParts {
    val totalSec = (millis.coerceAtLeast(0L) / 1000L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        ClockParts(
            primary = "$hours:${mins.toString().padStart(2, '0')}",
            secondary = secs.toString().padStart(2, '0'),
        )
    } else {
        ClockParts(
            primary = mins.toString().padStart(2, '0'),
            secondary = secs.toString().padStart(2, '0'),
        )
    }
}

@Composable
private fun MinimalClockFace(
    parts: ClockParts,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    fontFamily: FontFamily,
    baseSizeSp: Float,
) {
    val scaleFactor = if (parts.primary.length > 2) 0.78f else 1f
    val sp = (baseSizeSp * scaleFactor).sp
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = if (hideSeconds) "${parts.primary}m" else parts.primary,
            style =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.ExtraLight,
                fontSize = sp,
                color = digitColors.hour,
                fontFeatureSettings = "tnum",
            ),
        )
        if (!hideSeconds) {
            Text(
                text = ":",
                style =
                TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = sp,
                    color = digitColors.separator,
                ),
                modifier = Modifier.padding(horizontal = 2.dp),
            )
            Text(
                text = parts.secondary,
                style =
                TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.ExtraLight,
                    fontSize = sp,
                    color = digitColors.minute,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun FlipClockFace(
    parts: ClockParts,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    fontFamily: FontFamily,
    surfaceColor: Color,
    hairline: Color,
    tileSize: Dp,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FlipTile(
            text = if (hideSeconds) "${parts.primary}m" else parts.primary,
            color = digitColors.hour,
            surfaceColor = surfaceColor,
            hairline = hairline,
            fontFamily = fontFamily,
            tileSize = tileSize,
        )
        if (!hideSeconds) {
            FlipTile(
                text = parts.secondary,
                color = digitColors.minute,
                surfaceColor = surfaceColor,
                hairline = hairline,
                fontFamily = fontFamily,
                tileSize = tileSize,
            )
        }
    }
}

@Composable
private fun FlipTile(
    text: String,
    color: Color,
    surfaceColor: Color,
    hairline: Color,
    fontFamily: FontFamily,
    tileSize: Dp,
) {
    Box(
        modifier =
        Modifier
            .size(width = tileSize, height = tileSize * 1.12f)
            .clip(RoundedCornerShape(20.dp))
            .background(surfaceColor),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Light,
                fontSize = if (text.length > 2) 38.sp else 54.sp,
                color = color,
                fontFeatureSettings = "tnum",
            ),
        )
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(hairline),
        )
    }
}

@Composable
private fun RingClockFace(
    parts: ClockParts,
    progress: Float,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    trackColor: Color,
    fontFamily: FontFamily,
    diameter: Dp,
) {
    Box(
        modifier = Modifier.size(diameter),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 4.5.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke),
            )
            drawArc(
                color = digitColors.hour,
                startAngle = -90f,
                sweepAngle = 360f * progress,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        MinimalClockFace(
            parts = parts,
            hideSeconds = hideSeconds,
            digitColors = digitColors,
            fontFamily = fontFamily,
            baseSizeSp = 54f,
        )
    }
}

@Composable
private fun StackedClockFace(
    parts: ClockParts,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    fontFamily: FontFamily,
    isLandscape: Boolean,
    baseSizeSp: Float,
) {
    if (isLandscape) {
        MinimalClockFace(parts, hideSeconds, digitColors, fontFamily, baseSizeSp)
        return
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (hideSeconds) "${parts.primary}m" else parts.primary,
            style =
            TextStyle(
                fontFamily = fontFamily,
                fontWeight = FontWeight.Light,
                fontSize = baseSizeSp.sp,
                lineHeight = (baseSizeSp * 0.92f).sp,
                color = digitColors.hour,
                fontFeatureSettings = "tnum",
            ),
        )
        if (!hideSeconds) {
            Text(
                text = parts.secondary,
                style =
                TextStyle(
                    fontFamily = fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = baseSizeSp.sp,
                    lineHeight = (baseSizeSp * 0.92f).sp,
                    color = digitColors.minute,
                    fontFeatureSettings = "tnum",
                ),
            )
        }
    }
}

@Composable
private fun MonoClockFace(
    parts: ClockParts,
    hideSeconds: Boolean,
    digitColors: ClockDigitColors,
    fontFamily: FontFamily,
    baseSizeSp: Float,
) {
    val text = if (hideSeconds) "${parts.primary}m" else "${parts.primary}:${parts.secondary}"
    Text(
        text = text,
        style =
        TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = baseSizeSp.sp,
            letterSpacing = (-1.5).sp,
            color = digitColors.hour,
            fontFeatureSettings = "tnum",
        ),
    )
}
