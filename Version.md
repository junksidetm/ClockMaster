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
