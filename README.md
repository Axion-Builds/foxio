<div align="center">

<img src="docs/assets/foxio-logo.png" width="88" alt="Foxio" />

# Foxio

Minimalist focus timer, app blocker, and study tracker for Android.

[Download APK](https://github.com/Axion-Builds/foxio/releases/latest) &nbsp;·&nbsp; `Android 8–16` &nbsp;·&nbsp; `Offline` &nbsp;·&nbsp; `GPLv3`

</div>

---

## Screenshots

<!-- Drop your screenshots into docs/screenshots/ and replace the table below -->
<p align="center">
  <em>Screenshots coming soon — waiting for uploads in <code>docs/screenshots/</code></em>
</p>

<!--
<p align="center">
  <img src="docs/screenshots/1.png" width="195" alt="Home" />
  <img src="docs/screenshots/2.png" width="195" alt="Focus Mode" />
  <img src="docs/screenshots/3.png" width="195" alt="Report" />
  <img src="docs/screenshots/4.png" width="195" alt="Blocker" />
</p>
-->

---

## Overview

Foxio is built for deep focus without clutter or loopholes: a quiet full-screen timer paired with system-level app locking, short-form feed blocking, and local study analytics.

### Focus & Design
- **5 Clock Styles** — `Minimal`, `Flip`, `Ring`, `Stacked`, and `Mono`
- **Typography & Surfaces** — 10 bundled Open Font License typefaces, 6 Paper & Obsidian themes (+ Follow System), and custom hour, minute, and break colors
- **Pure Running Mode** — Navigation and chrome hide while active, leaving only your subject tag; hold `280ms` or drag to reveal timer controls
- **Always-Visible Timer** — Android 16 live status-bar countdown, optional draggable floating pill for fullscreen lectures, and Picture-in-Picture support

### Blocker & Tokens
| State | Behavior |
| :--- | :--- |
| **Focus** | Selected distracting apps stay locked; Reels & Shorts blocked |
| **Paused** | Apps remain locked to prevent pause-cheating |
| **Break** | Apps unlock automatically with break accent shift |
| **Token Pass** | Earned from completed focus time; tracked monotonically via `elapsedRealtime()` |

- **YouTube Study Filter** — Offline keyword & channel classification keeps lectures playable while catching distracting videos
- **Anti-Tamper Guard** — Blocks force-stop and accessibility deactivation in Settings while a session is locked

### Reports & Updates
- **Analytics** — `Today` / `7D` / `30D` Focus-vs-Wasted bar chart, **Studied by subject** breakdown directly below the chart, **Wasted by app**, and chronological Timeline
- **In-App Updates** — Verifies GitHub Releases over HTTPS with package ID, signing certificate, and SHA-256 digest checks

---

## Permissions

| Permission | Purpose | Scope |
| :--- | :--- | :--- |
| **Usage Access** | Foreground app lock & daily wasted-time stats | Local device only |
| **Accessibility Service** | Reels/Shorts shield, YouTube filter & Settings guard | Scoped to YouTube, Instagram & Settings |
| **Display Over Other Apps** | Draggable floating timer pill | Active only when enabled during a session |
| **Ignore Battery Optimizations** | Reliable alarms, blocker monitor & overlays | Optional |

---

## Build

```powershell
.\gradlew.bat spotlessCheck
.\gradlew.bat :androidApp:testFoxioDebugUnitTest
.\gradlew.bat :androidApp:assembleFoxioRelease
```

Release APKs are output to `androidApp/build/outputs/apk/foxio/release/`.

---

## License

GNU General Public License v3.0 ([COPYING.md](COPYING.md)).  
Timer engine and database persistence foundation derived from [Goodtime](https://github.com/adrcotfas/goodtime) (v3.3.0, GPLv3).
