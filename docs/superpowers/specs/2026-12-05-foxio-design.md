# Foxio Design Document

**Date:** 2026-12-05
**Base Project:** `adrcotfas/goodtime` (v3.3.0, GPLv3)
**Target Platform:** Android (`minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`)
**Package ID:** `com.foxio.focus`
**Distribution:** Standalone signed APK (`foxio` product flavor) with GPLv3 attribution to `adrcotfas/goodtime`

---

## 1. Intent & Why

Build **Foxio** on top of GoodTime's timer engine so it preserves GoodTime's exact core timer behavior while delivering:
1. **Aesthetics & Smoothness:** Clean, clutter-free native UI (no boxed-card outlines around every list, no AI neon/glow clichés, no emoji icons), Artefact `Motion.kt`-inspired spring curves, 6 minimal/paper-like backgrounds, 5 crafted clock faces, 10 Apple-vibe open-source fonts, independent custom HSV/Hex Hour & Minute colors, Break color shift, and an animated custom logo launch transition.
2. **Detailed, Readable Report & Timeline:** Full-day **Focused vs. Wasted** Regain-style Report (`Today` · `7D` · `30D`, persisted locally in Room so `30D` history is never lost when OEM `UsageStatsManager` prunes older days), smart YouTube Study vs. Distraction classification, per-app wasted time & block counts, and a day-grouped Timeline rail.
3. **Hardened App Blocker + Shorts/Reels Shield + Focus Tokens:** Full app blocking when Focus is running **or paused**, Break-time unlock for regular distracting apps, scoped `AccessibilityService` Shorts/Reels Shield, anti-force-stop/anti-uninstall Settings guard during active Focus, monotonic clock anti-cheat (`elapsedRealtime`), and time-based Focus Tokens (`1 hr focus = 1 token = 5 min global pass`).
4. **Always-Visible Focus Progress Outside the App:** Android 16+ Live Updates status-bar chip / Dynamic Island integration (`POST_PROMOTED_NOTIFICATIONS` / `setRequestPromotedOngoing`), GoodTime's Picture-in-Picture mini-window, and an optional draggable **Floating Timer Pill** (`SYSTEM_ALERT_WINDOW`) so students watching YouTube lectures never lose track of remaining Focus/Break time.
5. **BitChord-Style In-App Updater:** GitHub Releases updater with SHA-256, package ID, and signing-certificate verification.
6. **Lean APK & Cool Runtime:** Small APK size (`isMinifyEnabled = true`, `isShrinkResources = true`, `arm64-v8a` release split option, pure Compose Canvas charts, compact/variable OFL fonts), Baseline Profile AOT optimization, and zero idle background polling.

---

## 2. Goals, Non-Goals, and Anti-Goals

### Goals
- Preserve GoodTime's core engine (`TimerManager`, `TimerService`, `AlarmManagerHandler`, `BreakBudgetManager`, `StreakManager`), Room session database, DataStore settings persistence, and label/profile logic.
- Add a dedicated `foxio` product flavor (`applicationId = "com.foxio.focus"`, `isPro = true`, networking/blocker/overlay/installer permissions). *(Builder decision settled: `shared/commonMain` UI becomes Foxio's UI directly; `google` and `fdroid` remain compilable build targets without needing to preserve GoodTime's original UI screens.)*
- Onboarding flow asks the user to select their distracting apps on first launch and guides permission setup cleanly.
- Support automatic Portrait/Landscape rotation cleanly across all screens and clock faces.
- Provide a thorough post-completion architecture & feature walkthrough so the user understands how every module works.

### Non-Goals
- Changing GoodTime's core Pomodoro/Flow timer rules, alarms, or process-kill recovery.
- Supporting Google Play Billing, Play In-App Updates, or Google Drive backup inside `foxio`.
- Developing new iOS UI features (`iosMain` keeps compile-safe no-op `actual` stubs only).
- Bundling heavy ML/TFLite models or cloud LLM calls for YouTube classification (breaks lean APK & offline/battery goals).
- Counting individual Reels swipes (`1 token = 1 reel`).

### Anti-Goals (Failure Conditions)
- Adding Play/Pause/Style buttons onto the Home clock canvas.
- Leaving corner buttons or the bottom navigation bar visible while the Focus timer is running.
- Making tap-and-hold on the clock jump to Settings instead of revealing the 4 radial timer controls.
- Showing `2/4` streak or status/break-budget pills above the running clock (only the small dim tag name should appear).
- Allowing users to bypass the App Blocker simply by tapping **Pause**.
- Continuous 60fps shader loops or unthrottled Accessibility node-tree scans heating up the phone.

---

## 3. Architectural Approach (Chosen: Approach 1)

Add a **`foxio`** product flavor in `androidApp/build.gradle.kts`, upgrade `shared/src/commonMain` screens (`MainScreen`, `GoodtimeNavGraph`, `StatisticsScreen`, `SettingsScreen`, `OnboardingScreen`, `FoxioTheme`), and implement Android-native Blocker, UsageStats, Floating Overlay Pill, and GitHub Updater behind clean `expect/actual` (or Koin-bound) interfaces in `shared/src/androidMain` + `androidApp`, with no-op stubs in `iosMain`.

*(Approaches 2 & 3 — duplicating screens in `androidApp` or mutating `fdroid` directly — were rejected to avoid ViewModel duplication and F-Droid offline manifest conflicts.)*

---

## 4. Detailed Feature & UX Specification

### 4.1 Launch Animation & Onboarding
- **Animated Launch:** Keep `installSplashScreen()` (`androidx.core:core-splashscreen`) with clean `setOnExitAnimationListener` handoff into a snappy (450ms) Compose logo reveal using the user's Foxio logo — avoiding double-splash delays.
- **First-Run Onboarding:** In `OnboardingScreen`, include a **"Choose your distracting apps"** picker (lists installed user apps) plus guided permission cards for Usage Access, Display Over Other Apps, and Accessibility Service.

### 4.2 Home Screen, Gestures & Landscape
- **Idle / Paused State:**
  - **Top-left:** Tag pill button (opens Tag picker + `+ Add Tag`).
  - **Top-right:** Settings icon button.
  - **Center:** Selected clock face (`Minimal`, `Flip`, `Ring`, `Stacked`, `Mono`).
  - **Bottom:** Compact minimal 3-tab floating pill (**Home** · **Report** · **Block**). Tapping empty background when idle toggles bar visibility.
- **Active / Running State:**
  - Top-left Tag button, top-right Settings button, **and** bottom navigation bar all animate out smoothly.
  - **Only** the active tag name (e.g. `Science`) appears **just above the clock in small dim grey text**, plus the clock itself. GoodTime's `StatusIndicator`, `StreakIndicator` (`2/4`), and `BreakBudgetIndicator` are hidden from the active clock screen. *(Builder call: `showStatus`/`showStreak`/`showBreakBudget` toggles are retired in Foxio's UI.)*
- **Gestures:**
  - **Tap clock:** Start / Pause.
  - **Hold OR Drag clock:** When timer is active (running or paused), dims clock (`0.38f` alpha) and reveals the 4 radial `DialControl` options: Top (`+1m`), Left/Right (`Skip`), Bottom (`Reset / Stop`). Disabled when Idle. Long-press never opens Settings.
- **Break Visuals:** During Break / Long Break, the clock switches to a distinct **Break color** (customizable in Appearance).
- **Landscape:** Automatic orientation rotation enabled; all clock faces and dials scale cleanly for landscape height.

### 4.3 Status Bar Timer, Floating Island & Floating Pill (Outside App)
- **Android 16+ Live Updates / OEM Islands:** Enhance GoodTime's existing `NotificationArchManager` (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing(true)`) so Android 16/17 status bar chips, Samsung Now Bar, and compatible OEM islands display the live countdown timer cleanly (`setUsesChronometer(true)` + `setShowWhen(true)` / `MetricStyle` on API 37).
- **Picture-in-Picture:** Preserve GoodTime's `PipTimer` auto-enter option.
- **Draggable Floating Timer Pill (Works on Android 8–17 over any app, including fullscreen YouTube):** Optional toggle in Display settings using `SYSTEM_ALERT_WINDOW` — renders a tiny translucent pill (`24:18` + Focus/Break dot) in a screen corner, draggable anywhere, single tap opens Foxio. Zero animation loops; updates once per second only while active.

### 4.4 Aesthetic Customization (`Settings → Appearance & Clock`)
- **5 Clock Faces:** `Minimal`, `Flip` (split-flap depth + 3D second flip), `Ring` (Compose Canvas anti-aliased arc), `Stacked`, `Mono`.
- **10 Premium Open-Source Fonts (OFL variable/compact `.ttf`s):** `Inter`, `Plus Jakarta Sans`, `Outfit`, `DM Sans`, `Space Grotesk`, `JetBrains Mono`, `IBM Plex Mono`, `Instrument Serif`, `Cormorant Garamond`, `Manrope`.
- **Independent Colors:** Custom HSV/Hex color pickers + presets for **Hour / Primary digits**, **Minute / Seconds digits**, and **Break digits**, plus `Hide Seconds` and size/weight sliders. Custom Hour/Minute colors override `Label.colorIndex` on the clock while `Label.colorIndex` continues tinting Tag dots and Report tags.
- **6 Minimal & Paper Backgrounds:**
  - Light paper presets: `Warm Paper` (`#F5F1E8`), `Stone Linen` (`#ECEAE4`), `Sage Paper` (`#E8EFEA`)
  - Dark presets: `Carbon` (`#09090B`), `AMOLED` (`#000000`), `Midnight Ink` (`#0B0E17` → `#111827`)
  - *(Builder call: `Follow System` mode pairs the user's chosen Light paper preset with their chosen Dark preset automatically.)*
- **Motion Feel:** `Calm` · `Normal` · `Bouncy` using `CubicBezierEasing(0.32f, 0.72f, 0f, 1f)` and spring specs.

### 4.5 Report (Full-Day Wasted + YouTube Study Classification) & Timeline
- **Full-Day Wasted Tracking:** Measures total foreground time spent across user-selected distracting apps over the entire day (`Today`, `7D`, `30D`), persisted into a **Room daily usage & block-event snapshot table** so `30D` and older Timeline history remain accurate beyond OEM `UsageStatsManager` retention limits.
- **YouTube Study vs. Distracting Classification (During Active Focus):**
  - When YouTube is open during active Focus (and not blocked), the scoped `AccessibilityService` inspects video title & channel name (debounced every ~3s, never per-frame):
    - **Shorts** = always distracting (blocked unless token-unlocked).
    - **User Study Channel Whitelist** = always productive (never interrupted; not counted as Wasted).
    - **Editable Local Keyword Classifier** = Study keywords (`lecture`, `chapter`, `ncert`, `jee`, `neet`, `upsc`, `course`, `tutorial`, `coding`, `math`, `physics`, `chemistry`, `explained`, `revision`, `one shot`) vs. Distraction keywords (`vlog`, `prank`, `roast`, `comedy`, `gaming`, `reaction`, `meme`, `trailer`, `song`, `music video`).
    - Non-study YouTube videos during Focus trigger a calm prompt (*"Return to Focus"* or *"Allow Channel as Study"*). Time on approved YouTube study during Focus is excluded from **Wasted**; YouTube outside Focus or flagged distracting videos count as **Wasted**.
- **Report Overview:** Range toggle (`Today` · `7D` · `30D`), open Focus vs. Wasted summary + split bar + Goal % + Streak + Distractions Blocked, 7-Day Focus vs. Wasted dual-bar Canvas chart, and unified Breakdown (`Wasted by App` | `Focus by Tag`).
- **Timeline Tab:** Day-grouped vertical timeline rail (`Today`, `Yesterday` with daily Focus & Wasted totals), color-coded dots (Focus, Break, Shielded block), and GoodTime manual session add/edit.

### 4.6 App Blocker, Hardening & Focus Tokens
- **Lock Rules:**
  - **Focus Running OR Focus Paused:** All selected distracting apps remain **LOCKED** (prevents Pause-cheating).
  - **Break / Long Break:** Regular distracting apps **UNLOCK** automatically during Break (`Shorts & Reels Shield` remains governed by its own toggle / Focus Token pass unless user disables it).
- **Dual Detection & Anti-Tamper:**
  - Scoped `AccessibilityService` (instant `<100ms` reaction, `0%` idle CPU) + `UsageStatsManager.queryEvents()` fallback during active sessions.
  - **Settings Tamper Guard:** During active/paused Focus, if `com.android.settings` or Package Installer shows Foxio's App Info (`Force stop` / `Uninstall`) or Accessibility/Usage toggle screens, triggers `GLOBAL_ACTION_BACK` + Shield overlay.
  - **Monotonic Anti-Cheat:** Token earn counters and 5-minute unlock passes use monotonic `elapsedRealtime` + persisted monotonic anchors so changing the phone's system clock cannot cheat tokens or extend passes.
- **Focus Tokens:**
  - `1 hr completed Focus = 1 Token = 5 min global pass` (both thresholds configurable in Settings).
  - Partial Focus minutes accumulate continuously across completed Focus sessions (`2 x 30m = 1 token`). Breaks and manual Timeline entries do not earn tokens.
  - Spending 1 Token unlocks **all** blocked apps + Shorts/Reels globally for 5 minutes.

### 4.7 Organized Settings & BitChord-Style In-App Updater
- **Settings Push Sub-Screens:** `Appearance & Clock`, `Timer & Sessions` (full freedom: Countdown vs. Flow count-up, presets, custom durations, Long Break, Auto-start, Start of Day/Week), `Display & Behavior` (Keep Screen On, Fullscreen, Screensaver, DND, Show Over Lock Screen, PiP, Floating Timer Pill), `Notifications & Reminders`, `Blocker & Tokens`, `Backup, Updates & About`.
- **In-App Updater:** Checks `BuildConfig.UPDATE_REPO` GitHub `releases/latest` via lightweight HTTP, compares semver, downloads `.apk` to `cacheDir/updates`, verifies **SHA-256 checksum**, **`packageName == "com.foxio.focus"`**, and **signing certificate match**, then launches `FileProvider` + `ACTION_INSTALL_PACKAGE`.

---

## 5. Constraints & Left to the Builder
- **Toolchain & Code Quality:** Windows JDK 25 (`JVM_21`), `compileSdk = 37`, Gradle `9.9.2`. All new `.kt`/`.xml` files must pass Spotless GPLv3 header & `ktlint` checks, `:shared:testAndroidHostTest`, and `:androidApp:check`. Update `baselineProfile` for Foxio's new paths.
- **Left to the Builder:**
  - Exact Kotlin package/file layout, lightweight HTTP client (`OkHttp` or `HttpURLConnection`), Room migration version & entity definitions, HSV color picker composable, and exact YouTube/Instagram `AccessibilityNodeInfo` heuristic selectors + unit tests.
