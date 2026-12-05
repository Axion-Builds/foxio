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
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.abs
import kotlin.math.roundToInt

private val quickSwatches =
    listOf(
        0xFFFAFAFAL,
        0xFF8E8E93L,
        0xFF18181BL,
        0xFF60A5FAL,
        0xFF34D399L,
        0xFFFBBF24L,
        0xFFF97316L,
        0xFFC084FCL,
    )

@Composable
fun FoxioHsvColorPickerDialog(
    title: String,
    initialColorArgb: Long?,
    defaultColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Long?) -> Unit,
) {
    val palette = LocalFoxioPalette.current
    val initialColor = initialColorArgb?.let(::Color) ?: defaultColor
    val (initH, initS, initV) = remember(initialColor) { colorToHsv(initialColor) }

    var hue by remember { mutableFloatStateOf(initH) }
    var sat by remember { mutableFloatStateOf(initS) }
    var value by remember { mutableFloatStateOf(initV) }
    var hexInput by remember { mutableStateOf(formatHex(initialColor)) }

    val selectedColor = remember(hue, sat, value) { Color.hsv(hue, sat, value) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surfaceElevated,
        titleContentColor = palette.foreground,
        textContentColor = palette.foreground,
        title = { Text(title, fontSize = 17.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(148.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .pointerInput(hue) {
                            detectTapGestures { offset ->
                                sat = (offset.x / size.width).coerceIn(0f, 1f)
                                value = (1f - (offset.y / size.height)).coerceIn(0f, 1f)
                                hexInput = formatHex(Color.hsv(hue, sat, value))
                            }
                        }.pointerInput(hue) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                value = (1f - (change.position.y / size.height)).coerceIn(0f, 1f)
                                hexInput = formatHex(Color.hsv(hue, sat, value))
                            }
                        },
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val pureHue = Color.hsv(hue, 1f, 1f)
                        drawRect(Brush.horizontalGradient(listOf(Color.White, pureHue)))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val cx = sat * size.width
                        val cy = (1f - value) * size.height
                        drawCircle(Color.White, radius = 9.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(selectedColor, radius = 6.dp.toPx(), center = Offset(cx, cy))
                    }
                }

                Slider(
                    value = hue,
                    onValueChange = { nextHue ->
                        hue = nextHue.coerceIn(0f, 360f)
                        hexInput = formatHex(Color.hsv(hue, sat, value))
                    },
                    valueRange = 0f..360f,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    quickSwatches.forEach { argb ->
                        val swatchColor = Color(argb)
                        Box(
                            modifier =
                            Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(1.dp, palette.hairline, CircleShape)
                                .clickable {
                                    val (h, s, v) = colorToHsv(swatchColor)
                                    hue = h
                                    sat = s
                                    value = v
                                    hexInput = formatHex(swatchColor)
                                },
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier =
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(selectedColor)
                            .border(1.dp, palette.hairline, RoundedCornerShape(9.dp)),
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            hexInput = raw
                            parseHexColor(raw)?.let { parsed ->
                                val (h, s, v) = colorToHsv(parsed)
                                hue = h
                                sat = s
                                value = v
                            }
                        },
                        label = { Text("Hex") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { onConfirm(null) }) {
                    Text("Reset")
                }
                Spacer(Modifier.size(4.dp))
                TextButton(
                    onClick = {
                        val argb = selectedColor.toArgb().toLong() and 0xFFFFFFFFL
                        onConfirm(argb)
                    },
                ) {
                    Text("Apply")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

private fun formatHex(color: Color): String {
    val rgb = color.toArgb() and 0x00FFFFFF
    return "#" + rgb.toString(16).uppercase().padStart(6, '0')
}

private fun parseHexColor(raw: String): Color? {
    val cleaned = raw.trim().removePrefix("#")
    if (cleaned.length != 6) return null
    val rgb = cleaned.toLongOrNull(16) ?: return null
    return Color(0xFF000000L or rgb)
}

private fun colorToHsv(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val h =
        when {
            delta == 0f -> 0f
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
    val s = if (max == 0f) 0f else delta / max
    val v = max
    return Triple(if (abs(h) < 0.001f) 0f else h, s, v)
}
