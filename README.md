<div align="center">

<img src="docs/assets/foxio-logo.gif" width="116" alt="Foxio Logo" />

# Foxio

**A quiet, hard-to-bypass focus timer, app blocker, and study tracker for Android.**

<br />

<img src="docs/assets/foxio-pill-preview.svg" alt="Foxio Live Floating Pill and Compact Footprint" />

<br />

`Android 8–16` &nbsp;·&nbsp; `Kotlin Multiplatform & Compose` &nbsp;·&nbsp; `Zero Ads / Zero Tracking` &nbsp;·&nbsp; `GPLv3`

</div>

---

<div align="center">
  <img src="docs/assets/foxio-states.svg" alt="Foxio Focus, Pause, Break, and Monotonic Token States" />
</div>

---

## Screenshots

<!-- Drop your PNGs into docs/screenshots/ and uncomment the <img> grid below -->
| Home & Clock | Pure Running Mode | Focus vs Wasted Report | Blocker & Tokens |
| :---: | :---: | :---: | :---: |
| `docs/screenshots/home.png` | `docs/screenshots/running.png` | `docs/screenshots/report.png` | `docs/screenshots/block.png` |

<!--
<p align="center">
  <img src="docs/screenshots/home.png" width="195" alt="Foxio Home" />
  <img src="docs/screenshots/running.png" width="195" alt="Foxio Running Mode" />
  <img src="docs/screenshots/report.png" width="195" alt="Foxio Report" />
  <img src="docs/screenshots/block.png" width="195" alt="Foxio Blocker & Tokens" />
</p>
-->

---

## Why Foxio

Most timers stop blocking the moment you hit **Pause**, let Reels/Shorts slip through, or lock out YouTube even when you are watching a lecture. Foxio closes those loopholes while keeping the interface calm and minimal.

- **5 Custom Clocks & 10 Fonts** — `Minimal`, `Flip`, `Ring`, `Stacked`, and `Mono` clocks with 10 bundled OFL typefaces, 6 Paper/Obsidian themes (+ Follow System), and automatic break color shifts.
- **Pure Running Screen** — All chrome fades away when the timer starts, leaving only your subject tag; hold `280ms` or drag to bring up dial controls.
- **Zero Pause-Bypass Locking** — Blocked apps stay locked during both **Focus** and **Pause**, and open freely only during **Breaks**.
- **Reels, Shorts & YouTube Study Filter** — Instant short-form feed block plus offline lecture vs. distraction classification with your own approved study channels.
- **Monotonic Focus Tokens** — Earn unlock minutes through saved Focus time (`elapsedRealtime()`-backed so system clock changes cannot cheat a pass).
- **Always-Visible Overlays** — Android 16 promoted status-bar live countdown, draggable floating lecture pill, and Foxio-themed Picture-in-Picture.
- **Honest Analytics** — `Today` / `7D` / `30D` Focus vs. Wasted chart, **Studied by subject** directly below the graph, **Wasted by app**, and chronological Timeline.
- **Verified In-App Updater** — Checks GitHub Releases (`Axion-Builds/foxio`), picks your ABI APK (`~5.5 MB`), and requires HTTPS + SHA-256 + signing certificate match before installing.

---

## Permissions & Privacy

| Permission | Purpose | Scope |
| :--- | :--- | :--- |
| **Usage Access** | Foreground app locking & daily wasted-time totals | Local Room database only |
| **Accessibility Service** | Reels/Shorts shield, YouTube lecture filter & Settings anti-tamper | Scoped to Instagram, YouTube & Settings |
| **Display Over Other Apps** | Draggable floating timer pill during fullscreen study | Active only when toggled on during a session |
| **Battery Optimization** *(Optional)* | Keeps alarms, blocker monitor, and overlay reliable | Local device execution only |

---

## Build & Verify

```powershell
# Style & lint
.\gradlew.bat spotlessCheck

# Unit tests (updater + KMP domain/blocker/tokens)
.\gradlew.bat :androidApp:testFoxioDebugUnitTest :shared:testAndroidHostTest --tests "*Foxio*" --tests "*FocusTokenCalculatorTest*" --tests "*FinishedSessionsHandlerTest*" --tests "*BlockerPolicyTest*" --tests "*YouTubeStudyClassifierTest*" --tests "*NotificationArchManagerTest*" --tests "*HomeUiVisibilityTest*" --tests "*TimerManagerTest*" --tests "*StatsViewModelTest*"

# R8-shrunk release APKs (arm64-v8a, armeabi-v7a, universal)
.\gradlew.bat :androidApp:assembleFoxioRelease
```

Outputs are generated in `androidApp/build/outputs/apk/foxio/release/`.

---

## License & Acknowledgments

Licensed under **GNU General Public License v3.0** ([COPYING.md](COPYING.md)).  
Built on the KMP timer state and persistence core of [Goodtime](https://github.com/adrcotfas/goodtime) (v3.3.0, GPLv3) by Adrian Cotfas; custom UI, clock faces, app blocker, Reels/Shorts shield, YouTube study classifier, monotonic token system, overlays, analytics views, and verified updater were engineered for Foxio.
