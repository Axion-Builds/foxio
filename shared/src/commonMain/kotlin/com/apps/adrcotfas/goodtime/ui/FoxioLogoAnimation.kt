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

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.data.foxio.MotionFeel
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.foxio_logo_mark
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

/**
 * Smooth cold-launch logo reveal matching Foxio's luminous twisted hourglass mark.
 * Plays immediately after Android's matching obsidian splash screen hands off.
 */
@Composable
fun FoxioLaunchOverlay(
    feel: MotionFeel,
    readyToAnimate: Boolean = true,
    onFinished: () -> Unit,
) {
    val logoScale = remember { Animatable(0.72f) }
    val overlayAlpha = remember { Animatable(1f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(readyToAnimate) {
        if (!readyToAnimate) return@LaunchedEffect
        logoScale.animateTo(1f, animationSpec = FoxioMotionSpecs.floatSpring(feel))
        textAlpha.animateTo(1f, animationSpec = tween(220, easing = FoxioMotionSpecs.appleEaseOut))
        delay(280)
        overlayAlpha.animateTo(0f, animationSpec = tween(260, easing = FoxioMotionSpecs.appleEaseOut))
        onFinished()
    }

    Box(
        modifier =
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(Color(0xFF09090B))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            FoxioHourglassMark(
                modifier =
                Modifier
                    .size(96.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
            )
            Text(
                text = "Foxio",
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.1.sp,
                color = Color(0xFFFAFAFA),
                modifier =
                Modifier
                    .padding(top = 2.dp)
                    .graphicsLayer { alpha = textAlpha.value },
            )
        }
    }
}

@Composable
fun FoxioHourglassMark(
    modifier: Modifier = Modifier,
    color: Color = Color(0xFFFAFAFA),
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush =
                Brush.radialGradient(
                    colors = listOf(color.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width * 0.56f,
                ),
            )
        }
        Image(
            painter = painterResource(Res.drawable.foxio_logo_mark),
            contentDescription = "Foxio",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
