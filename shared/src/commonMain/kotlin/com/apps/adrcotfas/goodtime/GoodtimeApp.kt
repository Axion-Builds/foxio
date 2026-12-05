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
package com.apps.adrcotfas.goodtime

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.apps.adrcotfas.goodtime.bl.TimerForegroundMonitor
import com.apps.adrcotfas.goodtime.main.BlockDest
import com.apps.adrcotfas.goodtime.main.FoxioBottomNavPill
import com.apps.adrcotfas.goodtime.main.FoxioNavTab
import com.apps.adrcotfas.goodtime.main.MainDest
import com.apps.adrcotfas.goodtime.main.MainViewModel
import com.apps.adrcotfas.goodtime.main.OnboardingDest
import com.apps.adrcotfas.goodtime.main.StatsDest
import com.apps.adrcotfas.goodtime.main.route
import com.apps.adrcotfas.goodtime.platform.AppUpdaterBridge
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.apps.adrcotfas.goodtime.platform.PlatformContext
import com.apps.adrcotfas.goodtime.platform.configureSystemBars
import com.apps.adrcotfas.goodtime.platform.isFoxio
import com.apps.adrcotfas.goodtime.platform.setFullscreen
import com.apps.adrcotfas.goodtime.platform.setKeepScreenOn
import com.apps.adrcotfas.goodtime.platform.setShowWhenLocked
import com.apps.adrcotfas.goodtime.ui.FoxioBackgroundCanvas
import com.apps.adrcotfas.goodtime.ui.FoxioLaunchOverlay
import com.apps.adrcotfas.goodtime.ui.FoxioMotionSpecs
import com.apps.adrcotfas.goodtime.ui.FoxioNavTransitionPolicy
import com.apps.adrcotfas.goodtime.ui.FoxioTheme
import com.apps.adrcotfas.goodtime.ui.FoxioThemeResolver
import com.apps.adrcotfas.goodtime.ui.FoxioUpdateDialog
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.time.Duration.Companion.milliseconds

/**
 * Main composable for the Goodtime app.
 * Contains all navigation, theming, and core UI logic.
 * Platform-agnostic and shared between Android and iOS.
 *
 * @param platformContext Platform-specific context for accessing platform APIs
 * @param mainViewModel ViewModel for main app state
 * @param onUpdateClicked Callback for when user clicks update button (null on iOS, Google Play only)
 */
@Composable
fun GoodtimeApp(
    platformContext: PlatformContext,
    mainViewModel: MainViewModel,
    onUpdateClicked: (() -> Unit)? = null,
) {
    val coroutineScope = rememberCoroutineScope()
    val timerForegroundMonitor: TimerForegroundMonitor = koinInject()
    val appUpdaterBridge: AppUpdaterBridge = koinInject()
    val blockerBridge: BlockerBridge = koinInject()
    val updateState by appUpdaterBridge.state.collectAsStateWithLifecycle()

    val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()

    val resolvedPalette =
        FoxioThemeResolver.resolvePalette(
            preset = uiState.foxioAppearance.background,
            isSystemDark = isSystemInDarkTheme(),
        )
    val isDarkTheme = resolvedPalette.isDark
    var launchSplashDismissed by rememberSaveable { mutableStateOf(!isFoxio()) }
    LaunchedEffect(uiState.loading, uiState.foxioAppearance.launchAnimationEnabled) {
        if (!uiState.loading && !uiState.foxioAppearance.launchAnimationEnabled) {
            launchSplashDismissed = true
        }
    }
    LaunchedEffect(isDarkTheme) {
        platformContext.configureSystemBars(
            isDarkTheme = isDarkTheme,
        )
    }

    val showWhenLocked = uiState.showWhenLocked
    val isFinished = uiState.isFinished
    var isMainScreen by rememberSaveable { mutableStateOf(true) }

    // Handle show when locked
    LaunchedEffect(showWhenLocked) {
        platformContext.setShowWhenLocked(showWhenLocked)
    }

    // Keep the screen on only while a session is running or paused
    val keepScreenOn = uiState.keepScreenOn && uiState.isActive
    LaunchedEffect(keepScreenOn) {
        platformContext.setKeepScreenOn(keepScreenOn)
    }

    // Handle fullscreen mode without snapping system bars mid-back-transition
    val fullscreenMode = isMainScreen && uiState.fullscreenMode
    var fullScreenJob by remember { mutableStateOf<Job?>(null) }
    var previousIsMainScreen by remember { mutableStateOf(isMainScreen) }

    val hideBottomBar = remember { mutableStateOf(fullscreenMode) }

    LaunchedEffect(fullscreenMode, isMainScreen) {
        val delayHide =
            FoxioNavTransitionPolicy.shouldDelayFullscreenRestore(
                wasMainScreen = previousIsMainScreen,
                isMainScreen = isMainScreen,
                fullscreenEnabled = fullscreenMode,
            )
        previousIsMainScreen = isMainScreen
        if (!fullscreenMode) {
            fullScreenJob?.cancel()
            platformContext.setFullscreen(false)
            hideBottomBar.value = false
        } else {
            if (delayHide) {
                delay(FoxioMotionSpecs.screenDurationMs(uiState.foxioAppearance.motionFeel).milliseconds)
            }
            platformContext.setFullscreen(true)
            hideBottomBar.value = true
        }
    }

    LifecycleResumeEffect(Unit) {
        timerForegroundMonitor.onBringToForeground(coroutineScope)
        blockerBridge.setAppForeground(true)
        onPauseOrDispose {
            timerForegroundMonitor.onSendToBackground()
            blockerBridge.setAppForeground(false)
        }
    }

    val onSurfaceClick = {
        if (fullscreenMode) {
            fullScreenJob?.cancel()
            fullScreenJob =
                coroutineScope.launch {
                    platformContext.setFullscreen(false)
                    hideBottomBar.value = false
                    delay(3000.milliseconds)
                    platformContext.setFullscreen(true)
                    hideBottomBar.value = true
                }
        }
    }

    // Calculate start destination
    val startDestination =
        remember(uiState.showOnboarding) {
            if (uiState.showOnboarding) {
                OnboardingDest
            } else {
                MainDest
            }
        }

    FoxioTheme(appearance = uiState.foxioAppearance) {
        val navController = rememberNavController()
        val snackbarHostState = remember { SnackbarHostState() }

        DisposableEffect(navController) {
            val listener =
                NavController.OnDestinationChangedListener { _, destination, _ ->
                    isMainScreen = destination.route == MainDest.route
                }
            navController.addOnDestinationChangedListener(listener)
            onDispose { navController.removeOnDestinationChangedListener(listener) }
        }

        // Handle finished session navigation
        LaunchedEffect(isFinished) {
            if (isFinished) {
                navController.currentDestination?.route?.let {
                    val shouldNavigate = it != MainDest.route
                    if (shouldNavigate) {
                        navController.navigate(MainDest) {
                            popUpTo(MainDest) {
                                inclusive = true
                            }
                        }
                    }
                }
            }
        }

        ObserveSnackbarEvents(snackbarHostState, coroutineScope)

        FoxioBackgroundCanvas {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                    )
                },
            ) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val activeNavTab =
                    FoxioNavTransitionPolicy.resolveTabForRoute(navBackStackEntry?.destination?.route)
                var lastKnownTab by remember { mutableStateOf(FoxioNavTab.HOME) }
                if (activeNavTab != null) {
                    lastKnownTab = activeNavTab
                }
                val showBottomNavPill =
                    when (activeNavTab) {
                        FoxioNavTab.HOME -> !uiState.isActive && !hideBottomBar.value && !uiState.showTutorial
                        FoxioNavTab.REPORT, FoxioNavTab.BLOCK -> true
                        null -> false
                    }
                val motionFeel = uiState.foxioAppearance.motionFeel

                Box(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = startDestination,
                        enterTransition = {
                            FoxioNavTransitionPolicy.enterTransition(
                                feel = motionFeel,
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                            )
                        },
                        exitTransition = {
                            FoxioNavTransitionPolicy.exitTransition(
                                feel = motionFeel,
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                            )
                        },
                        popEnterTransition = {
                            FoxioNavTransitionPolicy.popEnterTransition(
                                feel = motionFeel,
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                            )
                        },
                        popExitTransition = {
                            FoxioNavTransitionPolicy.popExitTransition(
                                feel = motionFeel,
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                            )
                        },
                        predictivePopEnterTransition = { swipeEdge ->
                            FoxioNavTransitionPolicy.predictivePopEnterTransition(
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                                swipeEdge = swipeEdge,
                            )
                        },
                        predictivePopExitTransition = { swipeEdge ->
                            FoxioNavTransitionPolicy.predictivePopExitTransition(
                                fromRoute = initialState.destination.route,
                                toRoute = targetState.destination.route,
                                swipeEdge = swipeEdge,
                            )
                        },
                    ) {
                        goodtimeNavGraph(
                            navController = navController,
                            mainViewModel = mainViewModel,
                            onSurfaceClick = onSurfaceClick,
                            hideBottomBar = { hideBottomBar.value },
                            onUpdateClicked = onUpdateClicked,
                        )
                    }

                    FoxioBottomNavPill(
                        visible = showBottomNavPill,
                        selectedTab = activeNavTab ?: lastKnownTab,
                        onSelectTab = { tab ->
                            if (tab == activeNavTab) return@FoxioBottomNavPill
                            when (tab) {
                                FoxioNavTab.HOME -> {
                                    navController.popBackStack(MainDest, inclusive = false)
                                }

                                FoxioNavTab.REPORT -> {
                                    navController.navigate(StatsDest) {
                                        popUpTo(MainDest) {
                                            inclusive = false
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }

                                FoxioNavTab.BLOCK -> {
                                    navController.navigate(BlockDest) {
                                        popUpTo(MainDest) {
                                            inclusive = false
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            }
                        },
                        modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    )
                }
            }
            val shouldShowLaunchSplash =
                isFoxio() &&
                    !launchSplashDismissed &&
                    (uiState.loading || uiState.foxioAppearance.launchAnimationEnabled)
            if (shouldShowLaunchSplash) {
                FoxioLaunchOverlay(
                    feel = uiState.foxioAppearance.motionFeel,
                    readyToAnimate = !uiState.loading,
                    onFinished = { launchSplashDismissed = true },
                )
            }
            FoxioUpdateDialog(
                state = updateState,
                onDownload = appUpdaterBridge::downloadAndVerify,
                onInstall = appUpdaterBridge::installVerifiedApk,
                onDismiss = appUpdaterBridge::dismiss,
            )
        }
    }
}
