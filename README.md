<div align="center">

<img src="docs/assets/foxio-logo.png" width="76" alt="Foxio" />

# Foxio

Minimalist focus timer, app blocker, and study tracker for Android.

[Download APK](https://github.com/Axion-Builds/foxio/releases/latest) &nbsp;·&nbsp; `100% Free` &nbsp;·&nbsp; `Unlimited Labels` &nbsp;·&nbsp; `Android 8–16` &nbsp;·&nbsp; `GPLv3`

<br />

<img src="docs/screenshots/hero-showcase.jpg" width="100%" alt="Foxio Overview Showcase" />

</div>

---

## Inside Foxio

<table>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/running-timer.jpg" width="195" alt="Distraction-Free Running Mode" />
    </td>
    <td valign="middle">
      <h3>Distraction-Free Running Mode</h3>
      <p>All navigation and top chrome fade away the moment a session starts, leaving only your free subject label and split-colored clock.</p>
      <p><code>AMOLED</code> &nbsp;·&nbsp; <code>Free Subject Labels</code> &nbsp;·&nbsp; <code>Hold 280ms or Drag for Dial</code></p>
    </td>
  </tr>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/clocks-and-fonts.jpg" width="195" alt="5 Clock Faces and 10 OFL Fonts" />
    </td>
    <td valign="middle">
      <h3>5 Clocks &amp; 10 Bundled Fonts</h3>
      <p>Switch between <code>Minimal</code>, <code>Flip</code>, <code>Ring</code>, <code>Stacked</code>, and <code>Mono</code> faces paired with 10 Open Font License typefaces — including Inter, Plus Jakarta Sans, Outfit, JetBrains Mono, and Instrument Serif.</p>
      <p><code>5 Clock Faces</code> &nbsp;·&nbsp; <code>10 OFL Typefaces</code></p>
    </td>
  </tr>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/warm-paper-theme.jpg" width="195" alt="Warm Paper Theme and Color Customization" />
    </td>
    <td valign="middle">
      <h3>Paper &amp; Obsidian Surfaces</h3>
      <p>Six calibrated backgrounds ranging from <code>Warm Paper</code>, <code>Stone Linen</code>, and <code>Sage Paper</code> to <code>Carbon</code>, <code>AMOLED</code>, and <code>Midnight Ink</code> — with independent hour, minute, and break colors.</p>
      <p><code>6 Themes</code> &nbsp;·&nbsp; <code>Follow System</code> &nbsp;·&nbsp; <code>Break Color Shift</code></p>
    </td>
  </tr>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/midnight-ink-controls.jpg" width="195" alt="Midnight Ink Live Timer and Floating Pill Controls" />
    </td>
    <td valign="middle">
      <h3>Always-Visible Timer Overlays</h3>
      <p>Keep track of your session during fullscreen video lectures with the Android 16 live status-bar timer, draggable floating overlay pill, and themed Picture-in-Picture.</p>
      <p><code>Status Bar Live Timer</code> &nbsp;·&nbsp; <code>Floating Pill</code> &nbsp;·&nbsp; <code>PiP</code></p>
    </td>
  </tr>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/timeline-report.jpg" width="195" alt="Timeline and Subject Analytics" />
    </td>
    <td valign="middle">
      <h3>Timeline &amp; Subject Analytics</h3>
      <p>Inspect chronological focus sessions and shielded distraction attempts alongside <code>Today</code>, <code>7D</code>, and <code>30D</code> Focus-vs-Wasted charts, time studied per subject, and wasted time per app.</p>
      <p><code>Home · Report · Block</code> &nbsp;·&nbsp; <code>Subject Breakdown</code></p>
    </td>
  </tr>
  <tr>
    <td width="230" align="center">
      <img src="docs/screenshots/settings-hub.jpg" width="195" alt="Settings Hub and Blocker Configuration" />
    </td>
    <td valign="middle">
      <h3>Session &amp; Blocker Controls</h3>
      <p>Fine-tune countdown or count-up flow durations, auto-start behavior, daily goals, token earn/unlock rates, pause locking, and verified GitHub Release updates.</p>
      <p><code>Flow &amp; Pomodoro</code> &nbsp;·&nbsp; <code>Monotonic Tokens</code> &nbsp;·&nbsp; <code>Self-Updater</code></p>
    </td>
  </tr>
</table>

---

## App Blocker, Shorts Shield &amp; Free Labels

> **Short-Form Shield &amp; Study Freedom** — Automatically blocks **YouTube Shorts** and **Instagram Reels** without locking out full-length lectures, DM chats, or feeds, while **unlimited subject labels/tags** and every theme are **100% free** with zero paywalls.

| State | Behavior |
| :--- | :--- |
| **Focus** | Distracting apps stay locked; YouTube Shorts &amp; Instagram Reels blocked |
| **Paused** | Apps remain locked so pausing never bypasses focus rules |
| **Break** | Blocked apps unlock freely with automatic break color shift |
| **Token Pass** | Earned from completed focus sessions; expires monotonically via `elapsedRealtime()` |

- **YouTube Shorts &amp; Reels Blocker** — Exits short-form vertical video players automatically while letting regular study videos run uninterrupted.
- **YouTube Study Filter** — Offline keyword and approved-channel classifier keeps lectures playable while catching distracting videos.
- **Anti-Tamper Guard** — Blocks force-stop and accessibility deactivation attempts in System Settings during an active lock.

---

## Permissions

| Permission | Purpose | Scope |
| :--- | :--- | :--- |
| **Usage Access** | Foreground app lock &amp; daily wasted-time totals | Local device only |
| **Accessibility Service** | Reels/Shorts shield, YouTube filter &amp; Settings guard | Scoped to YouTube, Instagram &amp; Settings |
| **Display Over Other Apps** | Draggable floating timer pill | Active only when toggled on |
| **Battery Optimization** | Reliable alarms, blocker monitor &amp; overlays | Optional |

---

## Build &amp; License

```powershell
.\gradlew.bat spotlessCheck
.\gradlew.bat :androidApp:testFoxioDebugUnitTest
.\gradlew.bat :androidApp:assembleFoxioRelease
```

Release APKs are written to `androidApp/build/outputs/apk/foxio/release/`.  
Licensed under **GPLv3** ([COPYING.md](COPYING.md)) · Timer &amp; persistence foundation derived from [Goodtime](https://github.com/adrcotfas/goodtime) (v3.3.0).
