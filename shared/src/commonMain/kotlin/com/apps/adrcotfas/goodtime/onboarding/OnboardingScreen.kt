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
package com.apps.adrcotfas.goodtime.onboarding

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.backhandler.BackHandler
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.apps.adrcotfas.goodtime.billing.ProScreen
import com.apps.adrcotfas.goodtime.common.isPortrait
import com.apps.adrcotfas.goodtime.data.foxio.FoxioBlockerSettings
import com.apps.adrcotfas.goodtime.main.MainViewModel
import com.apps.adrcotfas.goodtime.platform.BlockerBridge
import com.apps.adrcotfas.goodtime.platform.InstalledAppInfo
import com.apps.adrcotfas.goodtime.platform.isFDroid
import com.apps.adrcotfas.goodtime.platform.isFoxio
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import goodtime_productivity.shared.generated.resources.Res
import goodtime_productivity.shared.generated.resources.intro1
import goodtime_productivity.shared.generated.resources.intro1_desc1
import goodtime_productivity.shared.generated.resources.intro1_desc2
import goodtime_productivity.shared.generated.resources.intro1_title
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun OnboardingScreen(
    viewModel: MainViewModel = koinViewModel(),
    blockerBridge: BlockerBridge = koinInject(),
) {
    val pages = if (isFoxio()) emptyList() else OnboardingPage.pages
    val totalPageCount = pages.size + 1
    val pagerState = rememberPagerState(pageCount = { totalPageCount })
    val coroutineScope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showPro by rememberSaveable { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var selectedDistractions by remember { mutableStateOf(FoxioBlockerSettings.DEFAULT_DISTRACTING_PACKAGES) }

    LaunchedEffect(Unit) {
        val loaded = blockerBridge.getInstalledUserApps()
        installedApps =
            loaded.ifEmpty {
                listOf(
                    InstalledAppInfo("com.instagram.android", "Instagram"),
                    InstalledAppInfo("com.google.android.youtube", "YouTube"),
                    InstalledAppInfo("com.twitter.android", "X"),
                    InstalledAppInfo("com.reddit.frontpage", "Reddit"),
                )
            }
    }

    val finish = {
        viewModel.saveOnboardingDistractingPackages(selectedDistractions)
        viewModel.setShowOnboarding(false)
    }

    if (showPro) {
        BackHandler { finish() }
        ProScreen(onNavigateBack = { finish() })
        return
    }

    BackHandler(pagerState.currentPage != 0) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(pagerState.currentPage - 1)
        }
    }

    Scaffold {
        Box(
            modifier =
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .systemBarsPadding(),
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxSize()
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                HorizontalPager(
                    state = pagerState,
                ) { page ->
                    if (page < pages.size) {
                        OnboardingPage(
                            title = stringResource(pages[page].title),
                            description1 = stringResource(pages[page].description1),
                            description2 = stringResource(pages[page].description2),
                            image = {
                                Image(
                                    painter = painterResource(pages[page].image),
                                    contentDescription = stringResource(pages[page].title),
                                )
                            },
                        )
                    } else {
                        DistractingAppsOnboardingPage(
                            apps = installedApps,
                            selectedPackages = selectedDistractions,
                            onToggle = { pkg ->
                                selectedDistractions =
                                    if (pkg in selectedDistractions) {
                                        selectedDistractions - pkg
                                    } else {
                                        selectedDistractions + pkg
                                    }
                            },
                        )
                    }
                }
            }

            val isLastPage = pagerState.currentPage == totalPageCount - 1

            FloatingActionButton(
                modifier =
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(32.dp)
                    .size(72.dp),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                elevation = FloatingActionButtonDefaults.bottomAppBarFabElevation(),
                shape = CircleShape,
                onClick = {
                    if (isLastPage) {
                        if (!isFDroid() && !isFoxio() && !uiState.isPro) {
                            showPro = true
                        } else {
                            finish()
                        }
                    } else {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
            ) {
                Crossfade(isLastPage, label = "onboarding button") {
                    if (it) {
                        Icon(Icons.Filled.Check, contentDescription = "Finish")
                    } else {
                        Icon(
                            Icons.AutoMirrored.Default.ArrowForward,
                            contentDescription = "Finish",
                        )
                    }
                }
            }

            if (totalPageCount > 1) {
                PageIndicator(
                    modifier =
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(32.dp),
                    pageCount = totalPageCount,
                    currentPage = pagerState.currentPage,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    selectionColor = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

@Composable
private fun DistractingAppsOnboardingPage(
    apps: List<InstalledAppInfo>,
    selectedPackages: Set<String>,
    onToggle: (String) -> Unit,
) {
    val palette = LocalFoxioPalette.current
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Text(
            text = "What distracts you most?",
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.foreground,
        )
        Text(
            text = "Foxio keeps these apps locked during active or paused Focus sessions.",
            fontSize = 14.sp,
            color = palette.muted,
            modifier = Modifier.padding(top = 6.dp, bottom = 16.dp),
        )
        LazyColumn(modifier = Modifier.weight(1f).padding(bottom = 72.dp)) {
            items(apps.size) { index ->
                val app = apps[index]
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.appName, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.foreground)
                        Text(app.packageName, fontSize = 11.5.sp, color = palette.muted)
                    }
                    Checkbox(
                        checked = app.packageName in selectedPackages,
                        onCheckedChange = { onToggle(app.packageName) },
                    )
                }
            }
        }
    }
}

@Composable
fun OnboardingPage(
    title: String,
    description1: String,
    description2: String,
    image: @Composable () -> Unit,
) {
    val isPortraitOrientation = isPortrait()
    if (isPortraitOrientation) {
        Column(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(32.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            image()
            Spacer(modifier = Modifier.padding(16.dp))
            OnboardingPageTextSection(title, description1, description2)
        }
    } else {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 64.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            image()
            Spacer(modifier = Modifier.padding(32.dp))
            OnboardingPageTextSection(title, description1, description2)
        }
    }
}

@Composable
fun OnboardingPageTextSection(
    title: String,
    description1: String,
    description2: String,
) {
    Column(
        modifier = Modifier.widthIn(max = 400.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
        Spacer(modifier = Modifier.padding(8.dp))
        Text(
            text = description1,
            style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(modifier = Modifier.padding(4.dp))
        Text(
            text = description2,
            style = MaterialTheme.typography.bodyMedium.copy(textAlign = TextAlign.Center),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
fun PageIndicator(
    color: Color,
    selectionColor: Color,
    modifier: Modifier = Modifier,
    pageCount: Int,
    currentPage: Int,
) {
    Row(
        modifier
            .height(18.dp)
            .widthIn(max = 128.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        repeat(pageCount) { iteration ->
            Box(
                modifier =
                Modifier
                    .padding(4.dp)
                    .clip(CircleShape)
                    .background(if (currentPage == iteration) selectionColor else color)
                    .size(10.dp),
            )
        }
    }
}

@Preview
@Composable
fun OnboardingPagePreview() {
    OnboardingPage(
        title = stringResource(Res.string.intro1_title),
        description1 = stringResource(Res.string.intro1_desc1),
        description2 = stringResource(Res.string.intro1_desc2),
        image = {
            Image(
                painter = painterResource(Res.drawable.intro1),
                contentDescription = stringResource(Res.string.intro1_title),
            )
        },
    )
}
