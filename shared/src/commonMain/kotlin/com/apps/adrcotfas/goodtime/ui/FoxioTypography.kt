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

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.apps.adrcotfas.goodtime.data.foxio.FoxioFont
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.cormorant_garamond
import goodtime_productivity.shared.generated.resources.dm_sans
import goodtime_productivity.shared.generated.resources.ibm_plex_mono
import goodtime_productivity.shared.generated.resources.instrument_serif
import goodtime_productivity.shared.generated.resources.inter
import goodtime_productivity.shared.generated.resources.jetbrains_mono
import goodtime_productivity.shared.generated.resources.manrope
import goodtime_productivity.shared.generated.resources.outfit
import goodtime_productivity.shared.generated.resources.plus_jakarta_sans
import goodtime_productivity.shared.generated.resources.space_grotesk
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.FontResource

@OptIn(ExperimentalTextApi::class)
@Composable
fun foxioFontFamily(
    font: FoxioFont,
    weight: Int = 300,
): FontFamily {
    val (res, isVariable) = foxioFontResource(font)
    return if (isVariable) {
        val supportedWeights = listOf(200, 300, 400, 500, 600, 700, weight.coerceIn(100, 900)).distinct()
        FontFamily(
            supportedWeights.map { w ->
                Font(
                    resource = res,
                    weight = FontWeight(w),
                    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
                )
            },
        )
    } else {
        FontFamily(Font(resource = res, weight = FontWeight.Normal))
    }
}

private fun foxioFontResource(font: FoxioFont): Pair<FontResource, Boolean> = when (font) {
    FoxioFont.INTER -> Res.font.inter to true
    FoxioFont.PLUS_JAKARTA_SANS -> Res.font.plus_jakarta_sans to true
    FoxioFont.OUTFIT -> Res.font.outfit to true
    FoxioFont.DM_SANS -> Res.font.dm_sans to true
    FoxioFont.SPACE_GROTESK -> Res.font.space_grotesk to true
    FoxioFont.JETBRAINS_MONO -> Res.font.jetbrains_mono to true
    FoxioFont.IBM_PLEX_MONO -> Res.font.ibm_plex_mono to false
    FoxioFont.INSTRUMENT_SERIF -> Res.font.instrument_serif to false
    FoxioFont.CORMORANT_GARAMOND -> Res.font.cormorant_garamond to true
    FoxioFont.MANROPE -> Res.font.manrope to true
}
