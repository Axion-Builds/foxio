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
package com.apps.adrcotfas.goodtime.data.foxio

import kotlinx.serialization.Serializable

@Serializable
enum class FoxioClockStyle(val displayName: String) {
    MINIMAL("Minimal"),
    FLIP("Flip"),
    RING("Ring"),
    STACKED("Stacked"),
    MONO("Mono"),
}

@Serializable
enum class FoxioFont(val displayName: String) {
    INTER("Inter"),
    PLUS_JAKARTA_SANS("Plus Jakarta Sans"),
    OUTFIT("Outfit"),
    DM_SANS("DM Sans"),
    SPACE_GROTESK("Space Grotesk"),
    JETBRAINS_MONO("JetBrains Mono"),
    IBM_PLEX_MONO("IBM Plex Mono"),
    INSTRUMENT_SERIF("Instrument Serif"),
    CORMORANT_GARAMOND("Cormorant"),
    MANROPE("Manrope"),
}

@Serializable
enum class FoxioBackgroundPreset(
    val displayName: String,
    val isDark: Boolean?,
) {
    FOLLOW_SYSTEM("Follow System", null),
    WARM_PAPER("Warm Paper", false),
    STONE_LINEN("Stone Linen", false),
    SAGE_PAPER("Sage Paper", false),
    CARBON("Carbon", true),
    AMOLED("AMOLED", true),
    MIDNIGHT_INK("Midnight Ink", true),
}

@Serializable
enum class MotionFeel(val displayName: String) {
    CALM("Calm"),
    NORMAL("Normal"),
    BOUNCY("Bouncy"),
}

@Serializable
data class FoxioAppearanceSettings(
    val clockStyle: FoxioClockStyle = FoxioClockStyle.MINIMAL,
    val font: FoxioFont = FoxioFont.INTER,
    val background: FoxioBackgroundPreset = FoxioBackgroundPreset.CARBON,
    val motionFeel: MotionFeel = MotionFeel.NORMAL,
    /** Nullable custom ARGB hex colors for Hour & Minute numerals; null resolves from theme foreground/muted. */
    val hourColorArgb: Long? = null,
    val minuteColorArgb: Long? = null,
    /** Accent color used automatically when Break timer is active (defaults to calm sky cyan). */
    val breakColorArgb: Long = 0xFF38BDF8L,
    val hideSeconds: Boolean = false,
    val statusBarLiveTimerEnabled: Boolean = true,
    val floatingPillEnabled: Boolean = false,
    val launchAnimationEnabled: Boolean = true,
)

@Serializable
data class FoxioBlockerSettings(
    val distractingPackages: Set<String> = DEFAULT_DISTRACTING_PACKAGES,
    val blockInstagramReels: Boolean = true,
    val blockYouTubeShorts: Boolean = true,
    val alwaysBlockShortForm: Boolean = false,
    val antiTamperSettingsGuard: Boolean = true,
    val youtubeStudyFilterEnabled: Boolean = true,
    val minutesPerToken: Int = DEFAULT_MINUTES_PER_TOKEN,
    val unlockMinutesPerToken: Int = DEFAULT_UNLOCK_MINUTES_PER_TOKEN,
    val dailyFocusGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val keepLockedOnPause: Boolean = true,
    val unlockRegularAppsOnBreak: Boolean = true,
    val onboardingPackagesSelected: Boolean = false,
) {
    fun validated(): FoxioBlockerSettings = copy(
        minutesPerToken = minutesPerToken.coerceIn(MIN_MINUTES_PER_TOKEN, MAX_MINUTES_PER_TOKEN),
        unlockMinutesPerToken = unlockMinutesPerToken.coerceIn(MIN_UNLOCK_MINUTES, MAX_UNLOCK_MINUTES),
        dailyFocusGoalMinutes = dailyFocusGoalMinutes.coerceIn(MIN_DAILY_GOAL_MINUTES, MAX_DAILY_GOAL_MINUTES),
    )

    companion object {
        const val DEFAULT_MINUTES_PER_TOKEN = 60
        const val DEFAULT_UNLOCK_MINUTES_PER_TOKEN = 5
        const val DEFAULT_DAILY_GOAL_MINUTES = 240
        const val MIN_MINUTES_PER_TOKEN = 10
        const val MAX_MINUTES_PER_TOKEN = 240
        const val MIN_UNLOCK_MINUTES = 1
        const val MAX_UNLOCK_MINUTES = 30
        const val MIN_DAILY_GOAL_MINUTES = 15
        const val MAX_DAILY_GOAL_MINUTES = 720

        val DEFAULT_DISTRACTING_PACKAGES: Set<String> =
            setOf(
                "com.instagram.android",
                "com.google.android.youtube",
                "com.twitter.android",
                "com.reddit.frontpage",
            )
    }
}
