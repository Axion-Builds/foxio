<div align="center">

<img src="docs/assets/foxio-logo.png" width="76" alt="Foxio" />

# Foxio

Minimalist focus timer, surgical app &amp; Shorts blocker, and study tracker for Android.

[Download APK](https://github.com/Axion-Builds/foxio/releases/latest) &nbsp;·&nbsp; `100% Free` &nbsp;·&nbsp; `Shorts & Reels Shield` &nbsp;·&nbsp; `Focus Tokens` &nbsp;·&nbsp; `Unlimited Labels` &nbsp;·&nbsp; `GPLv3`

<br />

<img src="docs/screenshots/hero-showcase.jpg" width="100%" alt="Foxio Overview Showcase" />

</div>

---

## Special thanks ❤️ to - Goodtime, for providing timer backend.
## Focus Shield &amp; Blocker - BLOCK ALL YT SHORTS AND REELS AND LOCK THE SCREEN SO U CAN FOCUS ,  ALL IN JUST 5MB

> **Block distractions, not your study tools.** Foxio removes short-form feeds and distracting apps while leaving full-length lectures, DMs, and unlimited subject tags **100% free**. - 

| Capability | How It Works |
| :--- | :--- |
| **YouTube Shorts &amp; Reels Shield** | Automatically exits **YouTube Shorts** and **Instagram Reels** without blocking regular videos, search, or Instagram DMs. |
| **YouTube Study Filter** | Offline title/channel filter lets lectures play uninterrupted and subtracts study sessions from wasted YouTube time. |
| **Focus Token Economy** | Complete focus sessions to earn timed unlock passes tracked monotonically (`elapsedRealtime()`), immune to clock edits. |
| **Pause Lock &amp; Anti-Tamper** | Keeps apps locked when **Paused**, optionally blocks apps **Always**, and guards Settings against force-stop or shield disable attempts. |

| Timer State | Blocker Behavior |
| :--- | :--- |
| **Focus** | Selected distracting apps stay locked; YouTube Shorts &amp; Instagram Reels blocked |
| **Paused** | Apps remain locked so pausing never bypasses your focus rules |
| **Break** | Blocked apps unlock automatically with a subtle break color shift |
| **Token Pass** | Spends 1 earned Focus Token for a timed unlock pass (`5m` default) |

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
