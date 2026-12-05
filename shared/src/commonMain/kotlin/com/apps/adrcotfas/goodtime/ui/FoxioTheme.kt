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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.apps.adrcotfas.goodtime.data.foxio.FoxioAppearanceSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBackgroundPreset

@Immutable
data class FoxioPalette(
    val preset: FoxioBackgroundPreset,
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val hairline: Color,
    val foreground: Color,
    val muted: Color,
    val accentWasted: Color,
    val accentBreak: Color,
    val accentFocus: Color,
)

@Immutable
data class ClockDigitColors(
    val hour: Color,
    val minute: Color,
    val separator: Color,
)

object FoxioThemeResolver {
    fun resolvePalette(
        preset: FoxioBackgroundPreset,
        isSystemDark: Boolean,
    ): FoxioPalette {
        val resolved =
            when (preset) {
                FoxioBackgroundPreset.FOLLOW_SYSTEM ->
                    if (isSystemDark) FoxioBackgroundPreset.CARBON else FoxioBackgroundPreset.WARM_PAPER

                else -> preset
            }
        return when (resolved) {
            FoxioBackgroundPreset.WARM_PAPER ->
                FoxioPalette(
                    preset = resolved,
                    isDark = false,
                    background = Color(0xFFF6F2EA),
                    surface = Color(0xFFECE6DA),
                    surfaceElevated = Color(0xFFE1D9CA),
                    hairline = Color(0x1418181B),
                    foreground = Color(0xFF18181B),
                    muted = Color(0xFF6B675E),
                    accentWasted = Color(0xFFEA580C),
                    accentBreak = Color(0xFF0284C7),
                    accentFocus = Color(0xFF18181B),
                )

            FoxioBackgroundPreset.STONE_LINEN ->
                FoxioPalette(
                    preset = resolved,
                    isDark = false,
                    background = Color(0xFFF1EEE8),
                    surface = Color(0xFFE7E2D9),
                    surfaceElevated = Color(0xFFDAD4C9),
                    hairline = Color(0x1418181B),
                    foreground = Color(0xFF1C1B18),
                    muted = Color(0xFF6E6B64),
                    accentWasted = Color(0xFFEA580C),
                    accentBreak = Color(0xFF0284C7),
                    accentFocus = Color(0xFF1C1B18),
                )

            FoxioBackgroundPreset.SAGE_PAPER ->
                FoxioPalette(
                    preset = resolved,
                    isDark = false,
                    background = Color(0xFFEEF2EC),
                    surface = Color(0xFFE2E8DF),
                    surfaceElevated = Color(0xFFD3DDD0),
                    hairline = Color(0x14141F17),
                    foreground = Color(0xFF152018),
                    muted = Color(0xFF5D6A60),
                    accentWasted = Color(0xFFEA580C),
                    accentBreak = Color(0xFF0284C7),
                    accentFocus = Color(0xFF152018),
                )

            FoxioBackgroundPreset.CARBON,
            FoxioBackgroundPreset.FOLLOW_SYSTEM,
            ->
                FoxioPalette(
                    preset = resolved,
                    isDark = true,
                    background = Color(0xFF09090B),
                    surface = Color(0xFF141417),
                    surfaceElevated = Color(0xFF1C1C21),
                    hairline = Color(0x14FFFFFF),
                    foreground = Color(0xFFFAFAFA),
                    muted = Color(0xFF8E8E93),
                    accentWasted = Color(0xFFF97316),
                    accentBreak = Color(0xFF38BDF8),
                    accentFocus = Color(0xFFFAFAFA),
                )

            FoxioBackgroundPreset.AMOLED ->
                FoxioPalette(
                    preset = resolved,
                    isDark = true,
                    background = Color(0xFF000000),
                    surface = Color(0xFF0D0D10),
                    surfaceElevated = Color(0xFF18181D),
                    hairline = Color(0x14FFFFFF),
                    foreground = Color(0xFFFAFAFA),
                    muted = Color(0xFF8E8E93),
                    accentWasted = Color(0xFFF97316),
                    accentBreak = Color(0xFF38BDF8),
                    accentFocus = Color(0xFFFAFAFA),
                )

            FoxioBackgroundPreset.MIDNIGHT_INK ->
                FoxioPalette(
                    preset = resolved,
                    isDark = true,
                    background = Color(0xFF0A0F1A),
                    surface = Color(0xFF121A2A),
                    surfaceElevated = Color(0xFF1B253A),
                    hairline = Color(0x14E2E8F0),
                    foreground = Color(0xFFF1F5F9),
                    muted = Color(0xFF94A3B8),
                    accentWasted = Color(0xFFF97316),
                    accentBreak = Color(0xFF38BDF8),
                    accentFocus = Color(0xFFF1F5F9),
                )
        }
    }

    fun resolveClockDigitColors(
        appearance: FoxioAppearanceSettings,
        palette: FoxioPalette,
        isBreak: Boolean,
    ): ClockDigitColors {
        if (isBreak) {
            val breakColor = Color(appearance.breakColorArgb)
            return ClockDigitColors(
                hour = breakColor,
                minute = breakColor,
                separator = breakColor.copy(alpha = 0.7f),
            )
        }
        val hour = appearance.hourColorArgb?.let(::Color) ?: palette.foreground
        val minute = appearance.minuteColorArgb?.let(::Color) ?: palette.muted
        return ClockDigitColors(
            hour = hour,
            minute = minute,
            separator = minute.copy(alpha = 0.55f),
        )
    }

    fun toMaterialColorScheme(palette: FoxioPalette): ColorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.foreground,
            onPrimary = palette.background,
            secondary = palette.accentBreak,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.background,
            onSurface = palette.foreground,
            surfaceVariant = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.accentWasted,
        )
    } else {
        lightColorScheme(
            primary = palette.foreground,
            onPrimary = palette.background,
            secondary = palette.accentBreak,
            background = palette.background,
            onBackground = palette.foreground,
            surface = palette.background,
            onSurface = palette.foreground,
            surfaceVariant = palette.surface,
            surfaceContainer = palette.surface,
            surfaceContainerHigh = palette.surfaceElevated,
            onSurfaceVariant = palette.muted,
            outline = palette.hairline,
            outlineVariant = palette.hairline,
            error = palette.accentWasted,
        )
    }
}

val LocalFoxioPalette =
    staticCompositionLocalOf {
        FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.CARBON, isSystemDark = true)
    }

val LocalFoxioAppearance =
    staticCompositionLocalOf {
        FoxioAppearanceSettings()
    }

@Composable
fun FoxioTheme(
    appearance: FoxioAppearanceSettings,
    content: @Composable () -> Unit,
) {
    val palette = FoxioThemeResolver.resolvePalette(appearance.background, isSystemInDarkTheme())
    val customColors = if (palette.isDark) LightColorsPalette else DarkColorsPalette
    CompositionLocalProvider(
        LocalFoxioPalette provides palette,
        LocalFoxioAppearance provides appearance,
        LocalMotionFeel provides appearance.motionFeel,
        LocalColorsPalette provides customColors,
    ) {
        MaterialTheme(
            colorScheme = FoxioThemeResolver.toMaterialColorScheme(palette),
            typography = appTypography(),
            content = content,
        )
    }
}

/**
 * Lightweight static ambient paper/obsidian surface with subtle top radial glow —
 * uses zero continuous frame loops to preserve battery and thermal headroom.
 */
@Composable
fun FoxioBackgroundCanvas(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalFoxioPalette.current
    Box(
        modifier =
        modifier
            .fillMaxSize()
            .background(palette.background),
    ) {
        if (!palette.isDark || palette.preset == FoxioBackgroundPreset.MIDNIGHT_INK) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowColor =
                    if (palette.isDark) {
                        Color(0x1A38BDF8)
                    } else {
                        Color(0x26FFFFFF)
                    }
                drawRect(
                    brush =
                    Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                        radius = size.maxDimension * 0.65f,
                    ),
                )
            }
        }
        content()
    }
}
