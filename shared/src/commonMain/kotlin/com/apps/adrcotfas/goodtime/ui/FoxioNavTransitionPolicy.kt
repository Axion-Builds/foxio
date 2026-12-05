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

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.apps.adrcotfas.goodtime.data.foxio.MotionFeel
import com.apps.adrcotfas.goodtime.main.BlockDest
import com.apps.adrcotfas.goodtime.main.FoxioNavTab
import com.apps.adrcotfas.goodtime.main.MainDest
import com.apps.adrcotfas.goodtime.main.StatsDest
import com.apps.adrcotfas.goodtime.main.route

/**
 * Pure transition policy separating top-level bottom-bar sibling tabs from hierarchical
 * push/pop screens and Android predictive edge-back gestures.
 */
object FoxioNavTransitionPolicy {
    private val tabRoutes =
        listOf(
            MainDest.route to FoxioNavTab.HOME,
            StatsDest.route to FoxioNavTab.REPORT,
            BlockDest.route to FoxioNavTab.BLOCK,
        )

    fun resolveTabForRoute(route: String?): FoxioNavTab? {
        if (route == null) return null
        return tabRoutes.firstOrNull { (prefix, _) ->
            route == prefix || route.startsWith("$prefix/") || route.startsWith("$prefix?")
        }?.second
    }

    /**
     * Returns +1 when moving right along the bottom bar, -1 when moving left,
     * or null when either destination is outside the top-level tabs.
     */
    fun tabDirection(
        fromRoute: String?,
        toRoute: String?,
    ): Int? {
        val fromTab = resolveTabForRoute(fromRoute) ?: return null
        val toTab = resolveTabForRoute(toRoute) ?: return null
        if (fromTab == toTab) return null
        return if (toTab.ordinal > fromTab.ordinal) 1 else -1
    }

    /**
     * Left-edge swipe (0) peels the current screen rightward (+1);
     * right-edge swipe (1) peels the current screen leftward (-1).
     */
    fun predictiveSwipeDirection(swipeEdge: Int): Int = if (swipeEdge == 1) -1 else 1

    /**
     * Delay hiding system bars briefly only when returning to Home from a pushed/tab screen
     * so WindowInsets collapse doesn't jerk the back animation mid-flight.
     */
    fun shouldDelayFullscreenRestore(
        wasMainScreen: Boolean,
        isMainScreen: Boolean,
        fullscreenEnabled: Boolean,
    ): Boolean = !wasMainScreen && isMainScreen && fullscreenEnabled

    fun enterTransition(
        feel: MotionFeel,
        fromRoute: String?,
        toRoute: String?,
    ): EnterTransition {
        val dir = tabDirection(fromRoute, toRoute)
        if (dir != null) {
            return tabEnter(feel, dir)
        }
        val pushSpec = FoxioMotionSpecs.screenTween<androidx.compose.ui.unit.IntOffset>(feel)
        return slideInHorizontally(animationSpec = pushSpec) { it } +
            fadeIn(animationSpec = tween(durationMillis = 70, easing = LinearEasing))
    }

    fun exitTransition(
        feel: MotionFeel,
        fromRoute: String?,
        toRoute: String?,
    ): ExitTransition {
        val dir = tabDirection(fromRoute, toRoute)
        if (dir != null) {
            return tabExit(feel, dir)
        }
        val offsetSpec = FoxioMotionSpecs.screenTween<androidx.compose.ui.unit.IntOffset>(feel)
        val floatSpec = FoxioMotionSpecs.screenTween<Float>(feel)
        return slideOutHorizontally(animationSpec = offsetSpec) { -it / 4 } +
            scaleOut(animationSpec = floatSpec, targetScale = 0.96f) +
            fadeOut(animationSpec = floatSpec, targetAlpha = 0.72f)
    }

    fun popEnterTransition(
        feel: MotionFeel,
        fromRoute: String?,
        toRoute: String?,
    ): EnterTransition {
        val dir = tabDirection(fromRoute, toRoute)
        if (dir != null) {
            return tabEnter(feel, dir)
        }
        val offsetSpec = FoxioMotionSpecs.screenTween<androidx.compose.ui.unit.IntOffset>(feel)
        val floatSpec = FoxioMotionSpecs.screenTween<Float>(feel)
        return slideInHorizontally(animationSpec = offsetSpec) { -it / 4 } +
            scaleIn(animationSpec = floatSpec, initialScale = 0.96f) +
            fadeIn(animationSpec = floatSpec, initialAlpha = 0.72f)
    }

    fun popExitTransition(
        feel: MotionFeel,
        fromRoute: String?,
        toRoute: String?,
    ): ExitTransition {
        val dir = tabDirection(fromRoute, toRoute)
        if (dir != null) {
            return tabExit(feel, dir)
        }
        val offsetSpec = FoxioMotionSpecs.screenTween<androidx.compose.ui.unit.IntOffset>(feel)
        return slideOutHorizontally(animationSpec = offsetSpec) { it }
    }

    fun predictivePopEnterTransition(
        fromRoute: String?,
        toRoute: String?,
        swipeEdge: Int,
    ): EnterTransition {
        val exitDir = predictiveSwipeDirection(swipeEdge)
        val linearOffset = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 300, easing = LinearEasing)
        val linearFloat = tween<Float>(durationMillis = 300, easing = LinearEasing)
        if (tabDirection(fromRoute, toRoute) != null) {
            return slideInHorizontally(animationSpec = linearOffset) { -exitDir * (it / 5) } +
                fadeIn(animationSpec = linearFloat, initialAlpha = 0.55f)
        }
        return slideInHorizontally(animationSpec = linearOffset) { -exitDir * (it / 4) } +
            scaleIn(animationSpec = linearFloat, initialScale = 0.96f) +
            fadeIn(animationSpec = linearFloat, initialAlpha = 0.72f)
    }

    fun predictivePopExitTransition(
        fromRoute: String?,
        toRoute: String?,
        swipeEdge: Int,
    ): ExitTransition {
        val exitDir = predictiveSwipeDirection(swipeEdge)
        val linearOffset = tween<androidx.compose.ui.unit.IntOffset>(durationMillis = 300, easing = LinearEasing)
        val linearFloat = tween<Float>(durationMillis = 300, easing = LinearEasing)
        if (tabDirection(fromRoute, toRoute) != null) {
            return slideOutHorizontally(animationSpec = linearOffset) { exitDir * (it / 4) } +
                fadeOut(animationSpec = linearFloat)
        }
        return slideOutHorizontally(animationSpec = linearOffset) { exitDir * it }
    }

    private fun tabEnter(
        feel: MotionFeel,
        dir: Int,
    ): EnterTransition {
        val ms = FoxioMotionSpecs.tabDurationMs(feel)
        val fadeDelay = (ms * 0.18f).toInt()
        val fadeMs = (ms - fadeDelay).coerceAtLeast(80)
        return slideInHorizontally(
            animationSpec = tween(durationMillis = ms, easing = FoxioMotionSpecs.appleEaseOut),
        ) { dir * (it / 5) } +
            fadeIn(
                animationSpec = tween(durationMillis = fadeMs, delayMillis = fadeDelay, easing = FoxioMotionSpecs.appleEaseOut),
            )
    }

    private fun tabExit(
        feel: MotionFeel,
        dir: Int,
    ): ExitTransition {
        val ms = FoxioMotionSpecs.tabDurationMs(feel)
        val fadeOutMs = (ms * 0.45f).toInt().coerceAtLeast(60)
        return slideOutHorizontally(
            animationSpec = tween(durationMillis = ms, easing = FoxioMotionSpecs.appleEaseOut),
        ) { -dir * (it / 8) } +
            fadeOut(
                animationSpec = tween(durationMillis = fadeOutMs, easing = LinearEasing),
            )
    }
}
