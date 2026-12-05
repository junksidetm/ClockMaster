# Version & Changelog History

## Project: Clock Master (Expressive Edition)
**Upstream Source:** [PranshulGG/ClockMaster](https://github.com/PranshulGG/ClockMaster) (`v2.2.0`, `4fdfc01`)
**UI/UX Integration Source:** [samuelbeckman/expressive-clock](https://github.com/samuelbeckman/expressive-clock) (`v0.1.21`, `0b5074b`)
**Workspace Rule:** Strict append-only history per `D:\code\GEMINI.md`

---

### [v2.3.0-expressive - Lock-Screen Wake/Full-Screen Fix & Expressive Clock v0.1.21 UI Port] - 2026-12-05 13:14:00 IST
- **Status:** Implemented, pending GitHub Actions CI build & `3334d261` verification
- **Lock-Screen Wake & Full-Screen Alarm/Timer Fixes:**
  - Updated `services/TimerAlarmService.kt` to use `CATEGORY_ALARM`, `PRIORITY_MAX`, `VISIBILITY_PUBLIC`, `setBypassDnd(true)`, `SCREEN_BRIGHT_WAKE_LOCK | ACQUIRE_CAUSES_WAKEUP`, and `setFullScreenIntent` targeting `AlarmActivity` (`MODE_TIMER` with `Stop` and `+1 min`).
  - Updated `services/alarmService.kt` (`AlarmServiceForeground`) so `fullScreenIntent` targets `AlarmActivity` (replacing `MainActivity`), uses `setBypassDnd(true)`, `PRIORITY_MAX`, `VISIBILITY_PUBLIC`, and acquires `SCREEN_BRIGHT_WAKE_LOCK | ACQUIRE_CAUSES_WAKEUP`.
  - Updated `receiver/alarmReceiver.kt` so locked and unlocked alarms always start `AlarmServiceForeground` and wake the display, and added `receiver/BootReceiver.kt` to restore enabled alarms after reboot.
  - Rewrote `AlarmActivity.kt` in Jetpack Compose with `singleInstance`, `setShowWhenLocked(true)`, `setTurnScreenOn(true)`, `FLAG_KEEP_SCREEN_ON`, disabled back-press, and Expressive Clock `ClockFace` + `WidePill` controls.
- **Expressive Clock `v0.1.21` UX/UI Integration:**
  - Ported `Google Sans Flex` variable typography, `MaterialExpressiveTheme` (`material3:1.5.0-alpha25`, `compose-bom-alpha:2026.07.01`), `ClockDock`, `WideClockPages` adaptive tablet layout, `AlarmsScreen` + `AlarmEditSheet` / `NewAlarmPickerSheet`, `WorldClockPanel` + `RotatingGlobe` + `AddCitySheet` (`world-cities.tsv.gzip`), `TimersScreen` (`Winder`, `StackedDigits`), and `StopwatchScreen` (`StopwatchFace`) via `expressive/ExpressiveBridge.kt` while retaining ClockMaster Room DB, Pomodoro, ScreenSaver, and Settings.
- **CI/CD Workflow:**
  - Added `.github/workflows/build.yml` for remote `assembleDebug` & `assembleRelease` builds on `ubuntu-latest`.

---

### [v2.3.0-expressive - CI Build Succeeded, WakeLock Ordering Hardened & Installed on 3334d261] - 2026-12-05 13:43:30 IST
- **Status:** Completed (100% — Ready for locked-screen alarm/timer verification)
- **CI/CD & Build Fixes:**
  - Upgraded Gradle wrapper to `9.4.1`, AGP to `9.2.1`, Kotlin to `2.4.0`, `compileSdk = 37`, `minSdk = 26`, and resolved Expressive UI imports/annotations (`SoundPlayback.kt`, `SinglePresetEditDialog.kt`, `WorldClockPanel.kt`, `ToggleButton`).
  - Ordered `startForeground(...)` before `WakeLock.acquire(...)` and added `Build.VERSION.SDK_INT < Build.VERSION_CODES.Q` direct `startActivity` launch when `!pm.isInteractive || km.isKeyguardLocked` in `AlarmServiceForeground` and `TimerAlarmService` (commit `d70b3c5`).
  - GitHub Actions run `47497623661` succeeded (`assembleDebug` + `assembleRelease`).
- **Tablet Verification (`3334d261`):**
  - Installed `com.pranshulgg.clockmaster` `v2.3.0-expressive` (`versionCode=24`, `31,851,615` bytes), whitelisted in `deviceidle`, ART-compiled with `speed-profile`, and launched `MainActivity` (`pid=18577`, `0` errors).

---

### [v2.3.1-expressive-perf - Tablet Alarms Performance & 1Hz Clock Optimization] - 2026-12-05 13:59:00 IST
- **Status:** Completed (100%)
- **Optimizations Applied (`2ca1fe6`, `29f9e09`, `ef21a51`):**
  - `WorldClockHeader.kt`: Replaced continuous 60 FPS `withFrameNanos` loop on `AnalogueWorldClock` with a 1 Hz ticker when idle (running 60 FPS only during the 680 ms `ClockHandMotion` zone-change transition).
  - `AlarmsScreen.kt`: Short-circuited `FixedEdgeBlurContainer` offscreen FBO compositing on `SDK_INT < 31` (Android 8.1 / Adreno 308), snapped alarm time weights directly between cached `WEIGHT_ON` / `WEIGHT_OFF` cuts instead of rasterizing 20 intermediate variable-font frames, and removed continuous empty-state `infiniteRepeatable` `Zzz` + bell shake loops.
  - `ExpressiveBridge.kt`: Reduced `HorizontalPager` `beyondViewportPageCount` from `3` to `1`.
- **CI/CD & Tablet Verification (`3334d261`):**
  - GitHub Actions run `47498684243` succeeded; installed cleanly onto `3334d261`, whitelisted in `deviceidle`, ART-compiled (`speed-profile`), and launched `MainActivity` (`pid=19677`, `0` errors).

---

### [v2.3.2-expressive - Signed R8 Release, Static ClockDock & Fast Tab Switching] - 2026-12-05 14:24:00 IST
- **Status:** Completed (100% — Verified on `3334d261` Lenovo TB-X304L)
- **Changes Applied (`74db2cc`, `4b6a29e`, `ef0a8f8`):**
  - Enabled R8 minification (`isMinifyEnabled = true`, `isShrinkResources = true`) and persistent release keystore signing (`junksidetm/ClockMaster` GitHub Secrets) via `.github/workflows/build.yml`, reducing release APK size from ~31.8 MB debug/unminified to `9,745,327` bytes.
  - `ClockDock.kt`: Removed all dock animations (`Animatable`, `addAlpha`/`addScale`/`dockShift`, `luminousElasticClickable`, tab icon rotation/scale, and `shadowElevation` glow); indicator offset now tracks `pagePosition` directly.
  - `ExpressiveBridge.kt` & `WideClockPages.kt`: Replaced slow `spring(380f, 0.86f)` / `spring(300f)` tab transitions with `tween(140, easing = FastOutSlowInEasing)` (`fadeIn(tween(110))` / `fadeOut(tween(80))`), scoped Timer/Stopwatch `StateFlow` collection to active tabs, set `beyondViewportPageCount = 0`, and gated `LayerOutsets` / `featheredVerticalViewport` / `MechanicalText` blur on `SDK_INT >= S`.
  - `WorldClockDigitalReadout.kt` & `WorldCitySurface.kt`: Short-circuited `WorldClockDigitalReadout` and `WorldClockCardTime` to a single lightweight `Text` composable on `SDK_INT < S` (eliminating 8× `WorldClockReel` + `InkTight` `rememberTextMeasurer()` allocations every second), and skipped 3-layer radial-gradient `clockLighting` on `SDK_INT < S`.
- **CI/CD & Tablet Verification (`3334d261`, `pid=20947`, `ZERO FATAL ERRORS`):**
  - GitHub Actions run `47500680542` (`ef0a8f8`) succeeded; `app-release.apk` (`9,745,327` bytes) installed with `adb install -r` and ART-compiled (`speed-profile`).
  - `dumpsys gfxinfo` (IDLE 3s on Alarms): `4 frames` rendered (down from `16`), `50th percentile: 25ms` (down from `109ms`), `90th percentile: 28ms` (down from `150ms`).
  - `dumpsys gfxinfo` (Warm Swipe `0 -> 1` / `1 -> 0`): `50th percentile: 24ms` / `31ms`, `90th percentile: 77ms` / `57ms` (down from `85ms` / `400ms`).
  - `dumpsys gfxinfo` (`ClockDock` taps): `Alarms -> World` (`50th: 21ms`, `90th: 105ms`), `World -> Timers` (`50th: 32ms`, `90th: 89ms`), `Timers -> Stopwatch` (`2 frames`, `50th: 23ms`), `Stopwatch -> Alarms` (`2 frames`, `50th: 21ms`).
