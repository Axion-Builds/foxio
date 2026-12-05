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
import kotlin.test.assertEquals

class YouTubeStudyClassifierTest {
    @Test
    fun `shorts UI is always classified as blocked when shorts shield active`() {
        assertEquals(
            YouTubeVerdict.SHORTS_BLOCKED,
            YouTubeStudyClassifier.classify(
                title = "Physics Shorts",
                channelName = "Physics Wallah",
                isShortsVisible = true,
                whitelistedChannels = setOf("physics wallah"),
                filterEnabled = true,
            ),
        )
    }

    @Test
    fun `whitelisted study channel always resolves to STUDY`() {
        assertEquals(
            YouTubeVerdict.STUDY,
            YouTubeStudyClassifier.classify(
                title = "Random Sunday Q&A",
                channelName = "  Physics Wallah ",
                isShortsVisible = false,
                whitelistedChannels = setOf("physics wallah"),
                filterEnabled = true,
            ),
        )
    }

    @Test
    fun `study keywords resolve to STUDY and distraction keywords resolve to DISTRACTING`() {
        assertEquals(
            YouTubeVerdict.STUDY,
            YouTubeStudyClassifier.classify(
                title = "Electrostatics Lecture 03 | Class 12 Physics",
                channelName = "Unverified Teacher",
                isShortsVisible = false,
                whitelistedChannels = emptySet(),
                filterEnabled = true,
            ),
        )
        assertEquals(
            YouTubeVerdict.DISTRACTING,
            YouTubeStudyClassifier.classify(
                title = "I Spent 50 Hours In A Prank Challenge Vlog!",
                channelName = "Entertainment Hub",
                isShortsVisible = false,
                whitelistedChannels = emptySet(),
                filterEnabled = true,
            ),
        )
    }

    @Test
    fun `null or empty title handles safely with NEUTRAL verdict`() {
        assertEquals(
            YouTubeVerdict.NEUTRAL,
            YouTubeStudyClassifier.classify(
                title = null,
                channelName = null,
                isShortsVisible = false,
                whitelistedChannels = emptySet(),
                filterEnabled = true,
            ),
        )
        assertEquals(
            YouTubeVerdict.NEUTRAL,
            YouTubeStudyClassifier.classify(
                title = "   ",
                channelName = "",
                isShortsVisible = false,
                whitelistedChannels = emptySet(),
                filterEnabled = true,
            ),
        )
    }
}
