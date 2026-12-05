# Foxio

**Minimalist focus timer, hardened app blocker, and study tracker for Android.**

> Forked from [adrcotfas/goodtime](https://github.com/adrcotfas/goodtime) (v3.3.0) under **GPLv3**.

---

## Screenshots

<!-- Add your screenshots into docs/screenshots/ and uncomment the <img> tags below -->
| Home & Clock | Running Mode | Report (Focus vs Wasted) | App Blocker & Tokens |
| :---: | :---: | :---: | :---: |
| `[home.png]` | `[running.png]` | `[report.png]` | `[block.png]` |
<!--
<p align="center">
  <img src="docs/screenshots/home.png" width="200" alt="Foxio Home" />
  <img src="docs/screenshots/running.png" width="200" alt="Foxio Pure Running Mode" />
  <img src="docs/screenshots/report.png" width="200" alt="Foxio Report & Subject Breakdown" />
  <img src="docs/screenshots/block.png" width="200" alt="Foxio Blocker & Tokens" />
</p>
-->

---

## Key Features

- **5 Clock Faces & 10 Fonts**: `Minimal`, `Flip`, `Ring`, `Stacked`, and `Mono` clocks paired with 10 bundled variable/static OFL typefaces, 6 paper/obsidian surfaces (+ Follow System), and custom hour/minute/break colors.
- **Pure Running Screen**: Top bar and bottom navigation hide while a session runs, leaving only the subtle tag above the clock; hold `280ms` or drag to reveal dial controls.
- **Strict Focus & Pause Locking**: Distracting apps stay locked while **Focusing** or **Paused**, and unlock automatically during **Breaks**.
- **Reels, Shorts & YouTube Study Filter**: Blocks Instagram Reels and YouTube Shorts; classifies watched YouTube titles against approved study channels and lecture keywords (all local, offline).
- **Monotonic Focus Tokens**: Earn tokens from completed focus sessions to unlock a temporary all-apps pass tracked via `elapsedRealtime()` (immune to wall-clock manipulation).
- **Anti-Tamper Guard**: Prevents force-stopping or disabling accessibility protections in System Settings while a focus session is active.
- **Status Bar Timer & Floating Pill**: Android 16 promoted live timer notification + draggable floating pill overlay over fullscreen lectures + themed Picture-in-Picture.
- **Report & Timeline**: `Today` / `7D` / `30D` Focus-vs-Wasted bar chart, **Studied by subject** breakdown right beneath the graph, **Wasted by app**, and chronological Timeline.
- **Verified In-App Updater**: Checks GitHub Releases (`Axion-Builds/foxio`), picks the matching ABI APK, and enforces HTTPS + `github.com` host allowlist + SHA-256 checksum + signing certificate verification.

---

## Permissions Explained

| Permission | Why Foxio Asks For It | Scope / Privacy |
| :--- | :--- | :--- |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Detects foreground distracting apps & builds daily wasted-time reports | 100% local Room DB; never leaves device |
| **Accessibility Service** | Detects Reels/Shorts, YouTube video titles, and Settings tamper attempts | Scoped only to YouTube, Instagram & System Settings |
| **Display Over Other Apps** | Draws the draggable floating timer pill above fullscreen lectures | Only active when toggled on during a session |
| **Ignore Battery Optimizations** | Keeps focus alarms, blocker monitor, and pill alive reliably | Optional; recommended on aggressive OEMs |

---

## Build & Verify

```powershell
# Format & lint check
.\gradlew.bat spotlessCheck

# Run unit tests (Foxio updater + core KMP domain/blocker/token suites)
.\gradlew.bat :androidApp:testFoxioDebugUnitTest :shared:testAndroidHostTest --tests "*Foxio*" --tests "*FocusTokenCalculatorTest*" --tests "*FinishedSessionsHandlerTest*" --tests "*BlockerPolicyTest*" --tests "*YouTubeStudyClassifierTest*" --tests "*NotificationArchManagerTest*" --tests "*HomeUiVisibilityTest*" --tests "*TimerManagerTest*" --tests "*StatsViewModelTest*"

# Build R8-shrunk release APKs (arm64-v8a, armeabi-v7a, universal)
.\gradlew.bat :androidApp:assembleFoxioRelease
```

Release outputs are written to `androidApp/build/outputs/apk/foxio/release/`.

> **Note for Release Maintainers**: When publishing a GitHub Release for in-app updates, attach ABI APKs and include their checksums in the release notes (`SHA-256: <64-hex>` or `<64-hex> <asset-filename>`).

---

## License

Licensed under the **GNU General Public License v3.0** — see [COPYING.md](COPYING.md).  
Based on [Goodtime](https://github.com/adrcotfas/goodtime) by Adrian Cotfas.
