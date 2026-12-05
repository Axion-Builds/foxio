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

import androidx.compose.ui.graphics.Color
import com.apps.adrcotfas.goodtime.data.foxio.FoxioAppearanceSettings
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBackgroundPreset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FoxioThemeResolverTest {
    @Test
    fun `paper presets resolve to light themes and dark presets resolve to dark themes`() {
        val warmPaper = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.WARM_PAPER, isSystemDark = true)
        assertFalse(warmPaper.isDark)
        assertEquals(Color(0xFFF6F2EA), warmPaper.background)

        val stoneLinen = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.STONE_LINEN, isSystemDark = true)
        assertFalse(stoneLinen.isDark)
        assertEquals(Color(0xFFF1EEE8), stoneLinen.background)

        val sagePaper = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.SAGE_PAPER, isSystemDark = true)
        assertFalse(sagePaper.isDark)
        assertEquals(Color(0xFFEEF2EC), sagePaper.background)

        val carbon = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.CARBON, isSystemDark = false)
        assertTrue(carbon.isDark)
        assertEquals(Color(0xFF09090B), carbon.background)

        val amoled = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.AMOLED, isSystemDark = false)
        assertTrue(amoled.isDark)
        assertEquals(Color(0xFF000000), amoled.background)

        val midnightInk = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.MIDNIGHT_INK, isSystemDark = false)
        assertTrue(midnightInk.isDark)
        assertEquals(Color(0xFF0A0F1A), midnightInk.background)
    }

    @Test
    fun `follow system pairs warm paper for light and carbon for dark`() {
        val systemLight = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.FOLLOW_SYSTEM, isSystemDark = false)
        assertFalse(systemLight.isDark)
        assertEquals(Color(0xFFF6F2EA), systemLight.background)

        val systemDark = FoxioThemeResolver.resolvePalette(FoxioBackgroundPreset.FOLLOW_SYSTEM, isSystemDark = true)
        assertTrue(systemDark.isDark)
        assertEquals(Color(0xFF09090B), systemDark.background)
    }

    @Test
    fun `clock digit colors shift cleanly on break while preserving custom focus colors`() {
        val appearance =
            FoxioAppearanceSettings(
                background = FoxioBackgroundPreset.CARBON,
                hourColorArgb = 0xFF60A5FAL,
                minuteColorArgb = 0xFFFBBF24L,
                breakColorArgb = 0xFF38BDF8L,
            )
        val focusColors =
            FoxioThemeResolver.resolveClockDigitColors(
                appearance = appearance,
                palette = FoxioThemeResolver.resolvePalette(appearance.background, isSystemDark = true),
                isBreak = false,
            )
        assertEquals(Color(0xFF60A5FA), focusColors.hour)
        assertEquals(Color(0xFFFBBF24), focusColors.minute)

        val breakColors =
            FoxioThemeResolver.resolveClockDigitColors(
                appearance = appearance,
                palette = FoxioThemeResolver.resolvePalette(appearance.background, isSystemDark = true),
                isBreak = true,
            )
        assertEquals(Color(0xFF38BDF8), breakColors.hour)
        assertEquals(Color(0xFF38BDF8), breakColors.minute)
    }
}
