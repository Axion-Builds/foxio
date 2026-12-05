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
package com.apps.adrcotfas.goodtime.blocker

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ShortFormDetectorTest {
    @Test
    fun `detects youtube shorts via reel_recycler, selected shorts tab, or player markers`() {
        assertTrue(
            ShortFormDetector.isYouTubeShortsVisible(
                viewIds = listOf("com.google.android.youtube:id/reel_recycler"),
                contentDescriptions = emptyList(),
                selectedTabLabels = emptyList(),
            ),
        )
        assertTrue(
            ShortFormDetector.isYouTubeShortsVisible(
                viewIds = emptyList(),
                contentDescriptions = emptyList(),
                selectedTabLabels = listOf("Shorts"),
            ),
        )
        assertTrue(
            ShortFormDetector.isYouTubeShortsVisible(
                viewIds = emptyList(),
                contentDescriptions = listOf("Like this video", "Remix this Short"),
                selectedTabLabels = emptyList(),
            ),
        )
        assertTrue(
            ShortFormDetector.isYouTubeShortsVisible(
                viewIds = listOf("com.google.android.youtube:id/reel_player_page_container"),
                contentDescriptions = emptyList(),
                selectedTabLabels = emptyList(),
            ),
        )
    }

    @Test
    fun `ignores youtube regular home feed or normal lecture player`() {
        assertFalse(
            ShortFormDetector.isYouTubeShortsVisible(
                viewIds = listOf("com.google.android.youtube:id/results", "com.google.android.youtube:id/player_view"),
                contentDescriptions = listOf("Shorts", "Play video", "MIT Physics Lecture 1"),
                selectedTabLabels = listOf("Home"),
            ),
        )
    }

    @Test
    fun `detects instagram reels via clips_viewer or selected reels tab while ignoring story tray`() {
        assertTrue(
            ShortFormDetector.isInstagramReelsVisible(
                viewIds = listOf("com.instagram.android:id/clips_viewer_container"),
                contentDescriptions = emptyList(),
                selectedTabLabels = emptyList(),
            ),
        )
        assertTrue(
            ShortFormDetector.isInstagramReelsVisible(
                viewIds = emptyList(),
                contentDescriptions = emptyList(),
                selectedTabLabels = listOf("Reels"),
            ),
        )
        assertFalse(
            ShortFormDetector.isInstagramReelsVisible(
                viewIds = listOf("com.instagram.android:id/reel_tray_container"),
                contentDescriptions = listOf("Your story"),
                selectedTabLabels = listOf("Home"),
            ),
        )
    }
}
