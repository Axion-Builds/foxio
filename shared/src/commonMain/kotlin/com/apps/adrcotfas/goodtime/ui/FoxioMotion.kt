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

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import com.apps.adrcotfas.goodtime.data.foxio.MotionFeel

/**
 * Foxio physical motion system inspired by Artefact Motion.kt and iOS fluid drawer curves.
 * All springs are critically damped or subtly underdamped for crisp feedback with zero jitter.
 */
object FoxioMotionSpecs {
    val appleEaseOut = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun floatSpring(feel: MotionFeel): FiniteAnimationSpec<Float> = when (feel) {
        MotionFeel.CALM -> spring(dampingRatio = 0.94f, stiffness = 300f)
        MotionFeel.NORMAL -> spring(dampingRatio = 0.85f, stiffness = 380f)
        MotionFeel.BOUNCY -> spring(dampingRatio = 0.72f, stiffness = 420f)
    }

    fun dpSpring(feel: MotionFeel): FiniteAnimationSpec<Dp> = when (feel) {
        MotionFeel.CALM -> spring(dampingRatio = 0.94f, stiffness = 320f)
        MotionFeel.NORMAL -> spring(dampingRatio = 0.86f, stiffness = 420f)
        MotionFeel.BOUNCY -> spring(dampingRatio = 0.74f, stiffness = 460f)
    }

    fun intOffsetSpring(feel: MotionFeel): FiniteAnimationSpec<IntOffset> = when (feel) {
        MotionFeel.CALM -> spring(dampingRatio = 0.94f, stiffness = 300f)
        MotionFeel.NORMAL -> spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = 380f)
        MotionFeel.BOUNCY -> spring(dampingRatio = 0.72f, stiffness = 420f)
    }

    fun screenDurationMs(feel: MotionFeel): Int = when (feel) {
        MotionFeel.CALM -> 320
        MotionFeel.NORMAL -> 280
        MotionFeel.BOUNCY -> 250
    }

    fun tabDurationMs(feel: MotionFeel): Int = when (feel) {
        MotionFeel.CALM -> 250
        MotionFeel.NORMAL -> 210
        MotionFeel.BOUNCY -> 185
    }

    fun <T> screenTween(feel: MotionFeel): FiniteAnimationSpec<T> = tween(durationMillis = screenDurationMs(feel), easing = appleEaseOut)
}

val LocalMotionFeel = staticCompositionLocalOf { MotionFeel.NORMAL }
