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

enum class YouTubeVerdict {
    STUDY,
    DISTRACTING,
    SHORTS_BLOCKED,
    NEUTRAL,
}

object YouTubeStudyClassifier {
    private val studyKeywords =
        listOf(
            "lecture", "ncert", "jee", "neet", "upsc", "gate", "tutorial", "course",
            "chapter", "physics", "chemistry", "maths", "mathematics", "calculus",
            "coding", "programming", "algorithm", "data structures", "playlist",
            "one shot", "revision", "syllabus", "khan academy", "mit ocw",
            "stanford", "cs50", "exam", "notes", "explained", "derivation",
            "organic", "inorganic", "biology", "history", "economics", "polity",
        )

    private val distractionKeywords =
        listOf(
            "shorts", "vlog", "prank", "roast", "reaction", "memes", "meme",
            "trailer", "comedy", "drama", "mrbeast", "carryminati", "triggered",
            "funny moments", "gaming live", "unboxing", "gossip", "highlight",
            "podcast clip", "challenge", "celebrity",
        )

    fun classify(
        title: String?,
        channelName: String?,
        isShortsVisible: Boolean,
        whitelistedChannels: Set<String>,
        filterEnabled: Boolean,
    ): YouTubeVerdict {
        if (isShortsVisible) return YouTubeVerdict.SHORTS_BLOCKED
        if (!filterEnabled) return YouTubeVerdict.NEUTRAL

        val normalizedChannel = channelName?.trim()?.lowercase()?.replace(Regex("\\s+"), " ").orEmpty()
        if (normalizedChannel.isNotEmpty() && whitelistedChannels.any { it.lowercase() == normalizedChannel }) {
            return YouTubeVerdict.STUDY
        }

        val combined = listOfNotNull(title, channelName).joinToString(" ").trim().lowercase()
        if (combined.isEmpty()) return YouTubeVerdict.NEUTRAL

        if (distractionKeywords.any { combined.contains(it) }) {
            return YouTubeVerdict.DISTRACTING
        }
        if (studyKeywords.any { combined.contains(it) }) {
            return YouTubeVerdict.STUDY
        }
        return YouTubeVerdict.NEUTRAL
    }
}
