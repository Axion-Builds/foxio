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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
actual fun FoxioAppIcon(
    packageName: String,
    contentDescription: String?,
    modifier: Modifier,
) {
    val palette = LocalFoxioPalette.current
    Box(
        modifier =
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(palette.surfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = (contentDescription?.firstOrNull() ?: '?').uppercaseChar().toString(),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.muted,
        )
    }
}
