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

object ShortFormDetector {
    private val youtubeViewIdMarkers =
        listOf(
            "reel_recycler",
            "reel_watch",
            "reel_player_page",
            "reel_watch_fragment",
            "reel_persistent",
            "reel_multi_format",
            "shorts_player",
            "reel_player",
            "reel_vod",
            "shorts_video",
            "reel_progress",
            "shorts_container",
            "shorts_pivot_container",
            "reel_pivot",
            "shorts_comment",
            "shorts_remix",
        )

    private val youtubeDescMarkers =
        listOf(
            "remix this short",
            "shorts player",
        )

    private val instagramViewIdMarkers =
        listOf(
            "clips_viewer",
            "reels_viewer",
            "clips_video_container",
            "clips_author",
            "clips_ufi",
            "clips_tab",
        )

    private val instagramDescMarkers =
        listOf(
            "reels player",
            "remix this reel",
        )

    fun isYouTubeShortsVisible(
        viewIds: List<String>,
        contentDescriptions: List<String>,
        selectedTabLabels: List<String>,
    ): Boolean {
        if (viewIds.any { id -> youtubeViewIdMarkers.any { marker -> id.contains(marker, ignoreCase = true) } }) {
            return true
        }
        if (selectedTabLabels.any { it.trim().equals("shorts", ignoreCase = true) }) {
            return true
        }
        return contentDescriptions.any { desc ->
            youtubeDescMarkers.any { marker -> desc.contains(marker, ignoreCase = true) }
        }
    }

    fun isInstagramReelsVisible(
        viewIds: List<String>,
        contentDescriptions: List<String>,
        selectedTabLabels: List<String>,
    ): Boolean {
        if (viewIds.any { id -> instagramViewIdMarkers.any { marker -> id.contains(marker, ignoreCase = true) } }) {
            return true
        }
        if (selectedTabLabels.any { it.trim().equals("reels", ignoreCase = true) }) {
            return true
        }
        return contentDescriptions.any { desc ->
            instagramDescMarkers.any { marker -> desc.contains(marker, ignoreCase = true) }
        }
    }
}
