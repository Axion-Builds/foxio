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
package com.apps.adrcotfas.goodtime.main

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.apps.adrcotfas.goodtime.ui.FoxioMotionSpecs
import com.apps.adrcotfas.goodtime.ui.LocalFoxioPalette
import com.apps.adrcotfas.goodtime.ui.LocalMotionFeel

enum class FoxioNavTab(
    val label: String,
    val icon: ImageVector,
) {
    HOME("Home", Icons.Outlined.Timer),
    REPORT("Report", Icons.Outlined.BarChart),
    BLOCK("Block", Icons.Outlined.Shield),
}

@Composable
fun FoxioHomeTopBar(
    visible: Boolean,
    tagName: String,
    badgeCount: Int,
    onTagClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalFoxioPalette.current
    val feel = LocalMotionFeel.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(FoxioMotionSpecs.screenTween(feel)),
        exit = fadeOut(FoxioMotionSpecs.screenTween(feel)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier =
                Modifier
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(0.75.dp, palette.hairline, CircleShape)
                    .clickable(onClick = onTagClick)
                    .padding(horizontal = 13.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Label,
                    contentDescription = "Tag",
                    tint = palette.muted,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = tagName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.foreground,
                )
            }

            Box(
                modifier =
                Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.surface)
                    .border(0.75.dp, palette.hairline, CircleShape)
                    .clickable(onClick = onSettingsClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = "Settings",
                    tint = palette.foreground,
                    modifier = Modifier.size(18.dp),
                )
                if (badgeCount > 0) {
                    Box(
                        modifier =
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(palette.accentWasted),
                    )
                }
            }
        }
    }
}

@Composable
fun FoxioBottomNavPill(
    selectedTab: FoxioNavTab,
    onSelectTab: (FoxioNavTab) -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    val palette = LocalFoxioPalette.current
    val feel = LocalMotionFeel.current
    AnimatedVisibility(
        visible = visible,
        enter =
        fadeIn(FoxioMotionSpecs.screenTween(feel)) +
            slideInVertically(FoxioMotionSpecs.intOffsetSpring(feel)) { it / 2 },
        exit =
        fadeOut(FoxioMotionSpecs.screenTween(feel)) +
            slideOutVertically(FoxioMotionSpecs.screenTween(feel)) { it / 2 },
        modifier = modifier,
    ) {
        BoxWithConstraints(
            modifier =
            Modifier
                .padding(horizontal = 32.dp, vertical = 14.dp)
                .fillMaxWidth()
                .height(50.dp)
                .clip(CircleShape)
                .background(palette.surface)
                .border(0.75.dp, palette.hairline, CircleShape)
                .padding(4.dp),
        ) {
            val tabWidth = maxWidth / FoxioNavTab.entries.size
            val selectedIndex = FoxioNavTab.entries.indexOf(selectedTab).coerceAtLeast(0)
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = FoxioMotionSpecs.dpSpring(feel),
                label = "navSlider",
            )
            Box(
                modifier =
                Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .height(42.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(palette.surfaceElevated),
            )
            Row(modifier = Modifier.fillMaxWidth()) {
                FoxioNavTab.entries.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tint = if (isSelected) palette.foreground else palette.muted
                    Row(
                        modifier =
                        Modifier
                            .weight(1f)
                            .height(42.dp)
                            .clip(CircleShape)
                            .clickable { onSelectTab(tab) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = tab.label,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = tint,
                            modifier = Modifier.padding(start = 5.dp),
                        )
                    }
                }
            }
        }
    }
}
