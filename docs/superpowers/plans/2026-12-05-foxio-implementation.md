# Foxio Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Transform GoodTime (`adrcotfas/goodtime` v3.3.0) into **Foxio** (`com.foxio.focus`), a lean, battery-cool Android focus & app-blocker app preserving GoodTime's timer engine while adding Foxio's design system, 5 clock faces, 10 Apple-vibe fonts, 6 minimal/paper backgrounds, Regain-style Report + Timeline, hardened App Blocker + Shorts/Reels Shield + Focus Tokens, Status Bar / Floating Pill timer, animated logo launch, and BitChord-style GitHub Releases updater.

**Architecture:** Add a `foxio` product flavor in `androidApp` (`com.foxio.focus`, `isPro = true`, networking/blocker/overlay/installer permissions), upgrade `shared/src/commonMain` UI screens with a unified `FoxioTheme` + `Motion.kt`-inspired animation specs, persist Focus Tokens and daily Wasted/Shield usage snapshots in Room (v10 migration), and implement Android-native Blocker (`UsageStatsManager` + scoped `AccessibilityService`), YouTube Study classifier, Floating Timer Pill, and GitHub APK Updater behind `expect/actual` / Koin interfaces (with compile-safe `iosMain` no-op stubs).

**Tech Stack:** Kotlin Multiplatform (`2.4.21`), Compose Multiplatform (`1.12.2`), Material 3, Room (`2.8.5`), DataStore Preferences (`1.3.0`), Koin (`4.2.2`), AGP (`9.5.2`), Gradle (`9.9.2`), JDK 25 (`JVM_21`), Spotless (`8.12.0`).

**Spec:** `docs/superpowers/specs/2026-12-05-foxio-design.md`

## Global Constraints
- Package ID for `foxio` flavor: `com.foxio.focus`; App name: `Foxio`; GPLv3 attribution to `adrcotfas/goodtime` preserved in license headers and About screen.
- Target Android SDK: `minSdk = 26`, `compileSdk = 37`, `targetSdk = 37`, `JvmTarget.JVM_21`.
- Preserve GoodTime's timer engine (`TimerManager`, `TimerService`, `AlarmManagerHandler`, `BreakBudgetManager`, `StreakManager`) and process-kill recovery untouched.
- Zero Play/Pause/Style buttons on Home clock canvas; active Focus hides corner buttons + bottom nav bar and displays only the dim tag name (`Science`) above the clock; tap-and-hold OR drag reveals `DialControl` (long-press never opens Settings).
- All `.kt` and `.xml` files must pass `./gradlew spotlessCheck`, `:shared:testAndroidHostTest`, and `:androidApp:assembleFoxioRelease` (with R8 minify + resource shrink enabled).
- Zero continuous 60fps shader loops or idle background polling; Blocker polling runs only during active/paused Focus or active token unlock; `AccessibilityService` scoped strictly to `com.instagram.android`, `com.google.android.youtube`, `com.android.settings`, `com.google.android.packageinstaller`, `com.android.packageinstaller`.

## Review Focus
1. **System clock manipulation on Focus Tokens & Unlock Passes:** Changing device wall-clock time forward/backward must not grant free tokens or cut short/extend a 5-minute unlock pass (`SystemClock.elapsedRealtime` + monotonic delta persistence).
2. **Pause-cheating & Break transition on App Blocker:** Pausing an active Focus timer must keep distracting apps locked; transitioning into Break must unlock regular distracting apps while keeping Shorts/Reels Shield governed by its toggle/token pass.
3. **Corrupted/partial DataStore or legacy `AppSettings` JSON decode:** Adding Foxio settings fields (`FoxioAppearanceSettings`, `BlockerSettings`) must default safely when upgrading or reading partial JSON without resetting user timer profiles or sessions.
4. **In-app APK updater tampering / wrong package / missing checksum:** `UpdateChecker` must reject downloaded APKs with mismatched `packageName`, failed SHA-256 checksum, or mismatched signing certificate and delete the cached `.apk`.
5. **YouTube Study classifier ambiguity & Shorts false-positives:** Approving a YouTube channel as Study must prevent future interruptions during Focus without unblocking YouTube Shorts, and missing/null `AccessibilityNodeInfo` text must never crash or throw NPE.

---

## File Structure Map

- **Build & Git Baseline:** `.git/`, `local.properties`, `gradle.properties`, `gradle/libs.versions.toml`, `androidApp/build.gradle.kts`, `androidApp/src/foxio/AndroidManifest.xml`, `androidApp/src/foxio/res/...`, `shared/src/androidMain/res/xml/file_paths.xml`.
- **Foxio Settings & Data (Room v10 + DataStore):**
  - Modify: `shared/src/commonMain/.../data/settings/AppSettings.kt`, `SettingsRepositoryImpl.kt`, `shared/src/commonMain/.../data/local/Database.kt`, `Migrations.kt`, `LocalDataModule.kt`.
  - Create: `shared/src/commonMain/.../data/foxio/FoxioSettings.kt`, `TokenWalletEntity.kt`, `DailyAppUsageEntity.kt`, `ShieldEventEntity.kt`, `StudyChannelEntity.kt`, `FoxioDao.kt`, `FoxioRepository.kt`.
- **Branding, Icons, Fonts & Splash Animation:**
  - Create: `shared/src/commonMain/composeResources/font/*.ttf` (10 compact OFL variable fonts), `shared/src/commonMain/.../ui/FoxioTypography.kt`, `FoxioTheme.kt`, `FoxioMotion.kt`, `FoxioLogoAnimation.kt`, `androidApp/src/foxio/res/mipmap-*/ic_launcher*.xml`.
  - Modify: `androidApp/src/main/kotlin/.../MainActivity.kt`, `shared/src/commonMain/.../GoodtimeApp.kt`.
- **Core UI Shell, Home, Report, Block, Organized Settings:**
  - Modify: `shared/src/commonMain/.../main/Destination.kt`, `GoodtimeNavGraph.kt`, `MainScreen.kt`, `TimerSection.kt`, `OnboardingScreen.kt`, `SettingsScreen.kt`, `UserInterfaceScreen.kt`, `StatisticsScreen.kt`, `OverviewTab.kt`, `TimelineTab.kt`.
  - Create: `shared/src/commonMain/.../main/FoxioBottomNav.kt`, `FoxioClockFaces.kt`, `shared/src/commonMain/.../ui/FoxioColorPicker.kt`, `FoxioComponents.kt`, `shared/src/commonMain/.../block/BlockScreen.kt`, `BlockViewModel.kt`, `shared/src/commonMain/.../stats/FoxioReportTab.kt`, `FoxioTimelineTab.kt`.
- **Android Blocker, YouTube Classifier, Status Bar Live Update & Floating Pill:**
  - Create: `shared/src/commonMain/.../platform/BlockerBridge.kt`, `shared/src/iosMain/.../platform/BlockerBridge.ios.kt`, `shared/src/androidMain/.../platform/BlockerBridge.android.kt`, `androidApp/src/foxio/kotlin/.../blocker/FoxioAccessibilityService.kt`, `YouTubeStudyClassifier.kt`, `UsageStatsTracker.kt`, `BlockerMonitorService.kt`, `FocusShieldActivity.kt`, `FloatingTimerPillService.kt`, `androidApp/src/foxio/res/xml/foxio_accessibility_config.xml`.
  - Modify: `shared/src/androidMain/.../bl/notifications/NotificationArchManager.kt`.
- **BitChord-Style GitHub Updater:**
  - Create: `shared/src/commonMain/.../platform/AppUpdaterBridge.kt`, `shared/src/iosMain/.../platform/AppUpdaterBridge.ios.kt`, `shared/src/androidMain/.../platform/AppUpdaterBridge.android.kt`, `androidApp/src/foxio/kotlin/.../updater/FoxioUpdateChecker.kt`, `FoxioUpdateDialog.kt`, `androidApp/src/foxio/kotlin/.../main/GoodtimeMainActivity.kt`, `androidApp/src/foxio/kotlin/.../billing/FoxioPurchaseManager.kt`, `androidApp/src/foxio/kotlin/.../di/BackupModule.androidFoxio.kt`, `androidApp/src/foxio/kotlin/.../backup/BackupScreen.androidFoxio.kt`.

---

### Task 1: Git Baseline, SDK Config & `foxio` Flavor Skeleton

**Files:**
- Create: `local.properties` (gitignored), `androidApp/src/foxio/AndroidManifest.xml`, `androidApp/src/foxio/kotlin/com/apps/adrcotfas/goodtime/billing/FoxioPurchaseManager.kt`, `androidApp/src/foxio/kotlin/com/apps/adrcotfas/goodtime/di/BackupModule.androidFoxio.kt`, `androidApp/src/foxio/kotlin/com/apps/adrcotfas/goodtime/backup/BackupScreen.androidFoxio.kt`, `androidApp/src/foxio/kotlin/com/apps/adrcotfas/goodtime/main/GoodtimeMainActivity.kt`
- Modify: `gradle.properties`, `androidApp/build.gradle.kts`, `shared/src/androidMain/res/xml/file_paths.xml`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/platform/PlatformConfiguration.kt`

**Interfaces:**
- Produces: Buildable `foxio` product flavor (`com.foxio.focus`, `BuildConfig.UPDATE_REPO`, `PurchaseManager` unlocking `isPro = true`).

- [ ] **Step 1: Initialize local Git baseline & verify `local.properties`**
  Run: `git init`, create `local.properties` with `sdk.dir=C:\\Android\\Sdk`, tune `gradle.properties` (`org.gradle.jvmargs=-Xmx4G -Dfile.encoding=UTF-8`, `kotlin.daemon.jvmargs=-Xmx2G`) for 16 GB Windows RAM, commit upstream baseline.
- [ ] **Step 2: Configure `foxio` flavor in `androidApp/build.gradle.kts` & `PlatformConfiguration.kt`**
  Add `create("foxio")` flavor (`dimension = "distribution"`, `applicationId = "com.foxio.focus"`, `BuildConfig.UPDATE_REPO`, `BuildConfig.IS_FOXIO`), release ABI splits (`arm64-v8a`, `armeabi-v7a` or universal flag), and `isFoxio()` helper if needed.
- [ ] **Step 3: Add `foxio` manifest permissions & `FileProvider` `updates/` cache path**
  Declare `INTERNET`, `ACCESS_NETWORK_STATE`, `PACKAGE_USAGE_STATS`, `SYSTEM_ALERT_WINDOW`, `REQUEST_INSTALL_PACKAGES` in `androidApp/src/foxio/AndroidManifest.xml`, and add `<cache-path name="updates" path="updates/" />` in `shared/src/androidMain/res/xml/file_paths.xml`.
- [ ] **Step 4: Add `FoxioPurchaseManager`, `BackupModule.androidFoxio`, `BackupScreen.androidFoxio`, and `GoodtimeMainActivity` stub**
  Mirror `fdroid` DI bindings with `isPro = true` so `:androidApp:compileFoxioDebugKotlin` compiles cleanly.
- [ ] **Step 5: Verify build & Spotless**
  Run: `.\gradlew.bat :androidApp:assembleFoxioDebug :shared:testAndroidHostTest spotlessCheck`
  Expected: PASS with 0 errors.
- [ ] **Step 6: Commit**
  `git add -A && git commit -m "chore: add foxio flavor skeleton and Android SDK config"`

---

### Task 2: Foxio Settings Models, Room v10 Migration & Token Wallet Engine

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/data/foxio/FoxioSettings.kt`, `TokenWalletEntity.kt`, `DailyAppUsageEntity.kt`, `ShieldEventEntity.kt`, `StudyChannelEntity.kt`, `FoxioDao.kt`, `FoxioRepository.kt`, `FocusTokenCalculator.kt`
- Modify: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/data/settings/AppSettings.kt`, `SettingsRepositoryImpl.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/data/local/Database.kt`, `Migrations.kt`, `LocalDataModule.kt`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/data/foxio/FocusTokenCalculatorTest.kt`, `shared/src/androidHostTest/kotlin/com/apps/adrcotfas/goodtime/data/local/FoxioMigrationTest.kt`

**Interfaces:**
- Consumes: `TimeProvider.elapsedRealtime()`
- Produces: `FoxioAppearanceSettings`, `FoxioClockStyle`, `FoxioFont`, `FoxioBackgroundPreset`, `MotionFeel`, `FoxioBlockerSettings`, `FoxioRepository` (monotonic token earn/spend, `30D` daily app usage snapshots, shield events, study channel whitelist).

- [ ] **Step 1: Write failing tests for Token math & Monotonic unlock anti-cheat (Review Focus #1 & #3)**
  In `FocusTokenCalculatorTest.kt`: test `accumulateFocusSeconds` across multiple sessions (`2 x 30m = 1 token`), verify wall-clock jumps do not advance `unlockRemainingMs(startedElapsedMs, nowElapsedMs, passDurationMs)`, verify negative/zero `elapsed` bounds, and verify unknown JSON keys in `FoxioAppearanceSettings` fall back safely.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FocusTokenCalculatorTest*"`
  Expected: FAIL (`FocusTokenCalculator` not defined).
- [ ] **Step 3: Implement `FoxioSettings.kt`, `FocusTokenCalculator.kt`, Room v10 entities (`MIGRATION_9_10`), `FoxioDao`, and `FoxioRepository`**
  Wire `foxioAppearance` and `foxioBlocker` into `AppSettings` + `SettingsRepositoryImpl` with safe `ignoreUnknownKeys` decoding, and export Room v10 schema to `shared/schemas/`.
- [ ] **Step 4: Write & run Room v9→v10 migration test + `FocusTokenCalculatorTest`**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FocusTokenCalculatorTest*" --tests "*FoxioMigrationTest*"`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(data): add Foxio settings, Room v10 snapshot tables, and monotonic token calculator"`

---

### Task 3: Brand Assets, 10 Apple-Vibe Fonts, Foxio Theme, Motion & Animated Logo Launch

**Files:**
- Create: `shared/src/commonMain/composeResources/font/*.ttf` (10 OFL variable/compact fonts: `inter`, `plus_jakarta_sans`, `outfit`, `dm_sans`, `space_grotesk`, `jetbrains_mono`, `ibm_plex_mono`, `instrument_serif`, `cormorant_garamond`, `manrope`), `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/ui/FoxioTheme.kt`, `FoxioMotion.kt`, `FoxioTypography.kt`, `FoxioComponents.kt`, `FoxioColorPicker.kt`, `FoxioLogoAnimation.kt`, `androidApp/src/foxio/res/drawable/ic_foxio_hourglass.xml`, `androidApp/src/foxio/res/mipmap-anydpi-v26/ic_launcher.xml`
- Modify: `androidApp/src/main/kotlin/com/apps/adrcotfas/goodtime/MainActivity.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/GoodtimeApp.kt`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/ui/FoxioThemeResolverTest.kt`

**Interfaces:**
- Consumes: `FoxioAppearanceSettings`, `FoxioBackgroundPreset`, `FoxioFont`, `MotionFeel`
- Produces: `FoxioTheme(...)`, `FoxioBackgroundCanvas(...)`, `FoxioFontFamily(font: FoxioFont, weight: Int)`, `FoxioMotionSpecs`, `FoxioHsvColorPickerDialog(...)`, `FoxioLaunchOverlay(...)`.

- [ ] **Step 1: Write failing test for background/theme & Break color resolution**
  In `FoxioThemeResolverTest.kt`: test all 6 background presets (`WarmPaper`, `StoneLinen`, `SagePaper`, `Carbon`, `AMOLED`, `MidnightInk`), `FollowSystem` light/dark pairing, and custom Hour/Minute vs Break color resolution.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FoxioThemeResolverTest*"`
  Expected: FAIL.
- [ ] **Step 3: Bundle the 10 compact OFL fonts, Foxio hourglass vector icon (from user's logo), `FoxioTheme`, `FoxioMotion`, `FoxioColorPicker`, and 450ms `FoxioLogoAnimation`**
  Configure `MainActivity` `installSplashScreen()` exit handoff into `FoxioLaunchOverlay` without double-splash delay.
- [ ] **Step 4: Run test & Spotless check**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FoxioThemeResolverTest*" spotlessCheck`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(ui): add Foxio theme, 10 fonts, color picker, motion specs, and animated logo"`

---

### Task 4: Pure Home Screen, 5 Clock Faces, Minimal 3-Tab Nav & Auto-Landscape

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/main/FoxioClockFaces.kt`, `FoxioBottomNav.kt`
- Modify: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/main/MainScreen.kt`, `TimerSection.kt`, `Destination.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/GoodtimeNavGraph.kt`, `GoodtimeApp.kt`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/main/HomeUiVisibilityTest.kt`

**Interfaces:**
- Consumes: `TimerViewModel`, `MainViewModel`, `FoxioTheme`, `FoxioMotionSpecs`
- Produces: `FoxioHomeScreen` with 5 clock faces (`Minimal`, `Flip`, `Ring`, `Stacked`, `Mono`), running/idle corner & nav visibility logic, hold-or-drag `DialControl` (never opens Settings), landscape-adaptive scaling, and 3-tab bottom pill (`Home` · `Report` · `Block`).

- [ ] **Step 1: Write failing unit tests for Home visibility state & DialControl trigger rules**
  Assert that when `isRunning == true`, `showCorners == false`, `showBottomNav == false`, `showTagAboveClock == true`, and `showStreakCount == false`; when `isIdle || isPaused`, corners & nav are visible; `DialControl` enables only when `isActive`.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*HomeUiVisibilityTest*"`
  Expected: FAIL.
- [ ] **Step 3: Implement `FoxioClockFaces.kt`, `FoxioBottomNav.kt`, and update `MainScreen.kt` / `TimerSection.kt` / `GoodtimeNavGraph.kt`**
  Defer second-by-second digit reads inside `Canvas` / `graphicsLayer` lambdas; remove `onLongClick` Settings jump so long-press + drag both open the 4 radial `DialControl` options (`+1m`, `Skip`, `Skip`, `Reset`).
- [ ] **Step 4: Run tests**
  Run: `.\gradlew.bat :shared:testAndroidHostTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(home): add 5 clock faces, pure running UI, 3-tab nav, and hold-dial controls"`

---

### Task 5: Android Blocker Engine, YouTube Study Classifier & Focus Shield

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/platform/BlockerBridge.kt`, `shared/src/iosMain/kotlin/com/apps/adrcotfas/goodtime/platform/BlockerBridge.ios.kt`, `shared/src/androidMain/kotlin/com/apps/adrcotfas/goodtime/platform/BlockerBridge.android.kt`, `androidApp/src/foxio/kotlin/com/foxio/focus/blocker/FoxioAccessibilityService.kt`, `YouTubeStudyClassifier.kt`, `UsageStatsTracker.kt`, `BlockerMonitorService.kt`, `FocusShieldActivity.kt`, `androidApp/src/foxio/res/xml/foxio_accessibility_config.xml`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/blocker/BlockerPolicyTest.kt`, `YouTubeStudyClassifierTest.kt`

**Interfaces:**
- Consumes: `TimerManager.timerData`, `FoxioRepository`
- Produces: `BlockerBridge` (installed user apps list, UsageStats sync, permission status/intents, token pass activation), `YouTubeStudyClassifier.classify(title, channel, whitelistedChannels)`.

- [ ] **Step 1: Write failing tests for Blocker lock states & YouTube classifier (Review Focus #2 & #5)**
  Test: Focus `RUNNING` -> blocked apps locked; Focus `PAUSED` -> blocked apps remain locked; `BREAK` / `LONG_BREAK` -> regular blocked apps unlocked while Shorts/Reels Shield remains controlled by toggle/token; active 5m Token pass -> all unlocked; YouTube Shorts/distracting title -> `DISTRACTING`; whitelisted channel or study keyword -> `STUDY`; null/empty title -> `NEUTRAL` (no crash).
- [ ] **Step 2: Run tests to verify they fail**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*BlockerPolicyTest*" --tests "*YouTubeStudyClassifierTest*"`
  Expected: FAIL.
- [ ] **Step 3: Implement `BlockerBridge`, `YouTubeStudyClassifier`, `UsageStatsTracker`, `FoxioAccessibilityService` (scoped + anti-Settings-tamper guard + 3s YouTube debounce), `BlockerMonitorService`, and `FocusShieldActivity`**
  Register service & activity in `androidApp/src/foxio/AndroidManifest.xml`.
- [ ] **Step 4: Run tests & compile `foxio` APK**
  Run: `.\gradlew.bat :shared:testAndroidHostTest :androidApp:compileFoxioDebugKotlin`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(blocker): add app blocker, scoped Reels/Shorts shield, anti-tamper guard, and YouTube classifier"`

---

### Task 6: Status Bar Live Timer Upgrade & Draggable Floating Timer Pill

**Files:**
- Create: `androidApp/src/foxio/kotlin/com/foxio/focus/overlay/FloatingTimerPillService.kt`
- Modify: `shared/src/androidMain/kotlin/com/apps/adrcotfas/goodtime/bl/notifications/NotificationArchManager.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/bl/TimerManager.kt` (listener hook only, zero timer logic change), `androidApp/src/foxio/AndroidManifest.xml`
- Test: `shared/src/androidHostTest/kotlin/com/apps/adrcotfas/goodtime/bl/NotificationArchManagerTest.kt`

**Interfaces:**
- Consumes: `DomainTimerData`, `FoxioAppearanceSettings.floatingPillEnabled`
- Produces: Upgraded Android 16+ `setPromotedOngoing` chronometer status-bar notification + optional draggable `FloatingTimerPillService` (`SYSTEM_ALERT_WINDOW`).

- [ ] **Step 1: Write failing test verifying chronometer/Live Update fields on API 36+ notifications**
  Assert `NotificationCompat.Builder` populates `setRequestPromotedOngoing(true)`, `setShowWhen(true)` while running on API 36+, and `setShortCriticalText` when paused.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*NotificationArchManagerTest*"`
  Expected: FAIL.
- [ ] **Step 3: Update `NotificationArchManager.kt` and implement `FloatingTimerPillService.kt`**
  Keep `FloatingTimerPillService` strictly lightweight (1-second handler tick only while `isActive`, zero animations when hidden).
- [ ] **Step 4: Run tests**
  Run: `.\gradlew.bat :shared:testAndroidHostTest :androidApp:compileFoxioDebugKotlin`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(timer-ui): upgrade status bar live timer and add draggable floating pill"`

---

### Task 7: Regain-Style Report, Readable Grouped Timeline & Block Tab

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/stats/FoxioReportTab.kt`, `FoxioTimelineTab.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/block/BlockScreen.kt`, `BlockViewModel.kt`
- Modify: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/stats/StatisticsScreen.kt`, `StatisticsViewModel.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/di/ViewModelModule.kt`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/stats/FoxioReportAggregationTest.kt`

**Interfaces:**
- Consumes: `StatisticsViewModel`, `FoxioRepository`, `BlockerBridge`
- Produces: `FoxioReportTab` (`Today`/`7D`/`30D`, Focus vs. Wasted summary, Compose Canvas 7-day chart, Wasted-by-App / Tags toggle), `FoxioTimelineTab` (day-grouped rail with Focus/Break/Shield events), `BlockScreen` (Tokens + Spend button + Shorts/Reels toggles + Distracting apps list + OEM battery guide).

- [ ] **Step 1: Write failing test for Report aggregation (`Today`/`7D`/`30D` Focus vs Wasted exclusion of approved YouTube study time)**
  Assert approved YouTube study minutes during Focus do not add to Wasted, and daily snapshots aggregate across `7D` and `30D`.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FoxioReportAggregationTest*"`
  Expected: FAIL.
- [ ] **Step 3: Implement `FoxioReportTab`, `FoxioTimelineTab`, `BlockScreen`, `BlockViewModel`, and wire `StatisticsScreen` + `ViewModelModule`**
  Follow the refined open-hero + inset-tonal-group layout (zero card outlines around lists, restrained `#F97316` accent for Wasted/Shielded).
- [ ] **Step 4: Run tests**
  Run: `.\gradlew.bat :shared:testAndroidHostTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(report-block): implement Regain-style Report, grouped Timeline, and Block tab"`

---

### Task 8: Organized Settings Sub-Screens & Distracting-Apps Onboarding

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/settings/FoxioSettingsSubScreens.kt`
- Modify: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/settings/SettingsScreen.kt`, `SettingsViewModel.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/settings/timerstyle/UserInterfaceScreen.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/onboarding/OnboardingScreen.kt`, `GoodtimeNavGraph.kt`, `Destination.kt`
- Test: `shared/src/commonTest/kotlin/com/apps/adrcotfas/goodtime/settings/FoxioSettingsValidationTest.kt`

**Interfaces:**
- Consumes: `SettingsViewModel`, `TimerProfileViewModel`, `BlockerBridge`, `AppUpdaterBridge`
- Produces: Organized push sub-screens (`Appearance & Clock`, `Timer & Sessions`, `Display & Behavior`, `Notifications & Reminders`, `Blocker & Tokens`, `Backup, Updates & About`), plus onboarding distracting-apps selector.

- [ ] **Step 1: Write failing tests for settings validation (token earn/unlock bounds, daily goal bounds)**
  Assert `minutesPerToken` clamped `[10..240]`, `unlockMinutesPerToken` clamped `[1..30]`, `dailyGoalMinutes` clamped `[15..720]`.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :shared:testAndroidHostTest --tests "*FoxioSettingsValidationTest*"`
  Expected: FAIL.
- [ ] **Step 3: Implement organized Settings push sub-screens (retaining all GoodTime Timer/Display/Notification/Backup controls + new Foxio customization/blocker/update rows) and update `OnboardingScreen`**
- [ ] **Step 4: Run tests**
  Run: `.\gradlew.bat :shared:testAndroidHostTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(settings): organize Settings sub-screens and add onboarding app picker"`

---

### Task 9: BitChord-Style GitHub Releases In-App APK Updater

**Files:**
- Create: `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/platform/AppUpdaterBridge.kt`, `shared/src/iosMain/kotlin/com/apps/adrcotfas/goodtime/platform/AppUpdaterBridge.ios.kt`, `shared/src/androidMain/kotlin/com/apps/adrcotfas/goodtime/platform/AppUpdaterBridge.android.kt`, `androidApp/src/foxio/kotlin/com/foxio/focus/updater/FoxioUpdateChecker.kt`, `FoxioUpdateDialog.kt`
- Modify: `androidApp/src/foxio/kotlin/com/apps/adrcotfas/goodtime/main/GoodtimeMainActivity.kt`, `shared/src/commonMain/kotlin/com/apps/adrcotfas/goodtime/GoodtimeApp.kt`
- Test: `androidApp/src/test/kotlin/com/foxio/focus/updater/FoxioUpdateCheckerTest.kt`

**Interfaces:**
- Consumes: `BuildConfig.UPDATE_REPO`, `FileProvider` (`${applicationId}.provider`)
- Produces: `FoxioUpdateChecker` (GitHub `releases/latest` fetch, semver check, ABI asset selection, streaming APK download to `cacheDir/updates`, SHA-256 + `packageName` + signing cert verification, `ACTION_INSTALL_PACKAGE`).

- [ ] **Step 1: Write failing tests for semver comparison, ABI asset selection, SHA-256 verification & package/cert rejection (Review Focus #4)**
  Test `"1.10.0" > "1.9.0"`, pre-release `-beta1 < release`, `arm64-v8a` preferred over universal, mismatched SHA-256 deletes file and emits `Failed`, wrong `packageName` rejected.
- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :androidApp:testFoxioDebugUnitTest --tests "*FoxioUpdateCheckerTest*"`
  Expected: FAIL.
- [ ] **Step 3: Implement `FoxioUpdateChecker` (using `HttpURLConnection` for 0 KB extra HTTP dependency bloat), `FoxioUpdateDialog`, and wire `GoodtimeMainActivity.triggerAppUpdate()`**
- [ ] **Step 4: Run tests**
  Run: `.\gradlew.bat :androidApp:testFoxioDebugUnitTest`
  Expected: PASS.
- [ ] **Step 5: Commit**
  `git commit -m "feat(updater): add BitChord-style GitHub Releases APK updater with SHA-256 verification"`

---

### Task 10: Baseline Profile, Final Verification & Release APK Build

**Files:**
- Modify: `baselineProfile/src/main/kotlin/...`, `androidApp/proguard-rules.pro`

- [ ] **Step 1: Update ProGuard rules & verify Spotless + all unit tests**
  Run: `.\gradlew.bat spotlessApply spotlessCheck :shared:testAndroidHostTest :androidApp:testFoxioDebugUnitTest`
  Expected: PASS.
- [ ] **Step 2: Build minified Foxio Release APK & verify APK size**
  Run: `.\gradlew.bat :androidApp:assembleFoxioRelease`
  Expected: Release `.apk` generated under `androidApp/build/outputs/apk/foxio/release/` cleanly, and verify APK size.
- [ ] **Step 3: Final commit**
  `git commit -m "chore(release): verify Foxio release APK, tests, and spotless"`
- [ ] **Step 4: Explain every module & feature clearly to the user (post-completion walkthrough)**
