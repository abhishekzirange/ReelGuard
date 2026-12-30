# ReelGuard – Digital Discipline & Screen Time Control

ReelGuard is an offline-first, native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, **UsageStatsManager**, **AccessibilityService**, and **Android Keystore** encryption. It helps reduce addictive short-video consumption (YouTube Shorts, Instagram Reels, Facebook Reels, TikTok), tracks real mobile usage, interrupts compulsive scrolling, and enforces self-imposed daily limits with PIN protection.

> **100% Offline & Private:** ReelGuard intentionally does **not** request the `INTERNET` permission. No account, no cloud sync, no subscription, and zero analytics SDKs.

---

## Features

- **Real-Time Usage Tracking (`UsageStatsManager`)**:
  - Total mobile screen time today, remaining allowed time, app opening counts
  - Breakdown for Instagram, YouTube, Facebook, and other monitored social apps (configurable list + custom installed apps)
  - Persisted in a local Room database so restart/reboot never resets daily totals
- **Best-Effort Shorts & Reels Detection (`AccessibilityService`)**:
  - Monitors UI signals (view resource IDs, window class names, visible labels) for YouTube Shorts, Instagram Reels, Facebook Reels, and TikTok
  - Debounced scroll-transition estimation (`TYPE_VIEW_SCROLLED`) + duration fallback
  - Explicitly labels all short-video counts as **estimates** with confidence tags (`HIGH`, `MEDIUM`, `LOW_FALLBACK`, `MANUAL`)
  - Includes a **Manual Log** dialog so users can record or adjust sessions if an app update alters UI signals
- **Daily Limits & Smart Blocking**:
  - Defaults: YouTube Shorts (20m), Instagram Reels (15m), Instagram overall (30m), YouTube overall (45m), Facebook overall (30m), Total social media (90m), Total screen time (4h)
  - Separate **Weekday** and **Weekend** limits per rule
  - Configurable **daily reset time** (e.g., 12:00 AM, 3:00 AM, 4:00 AM, 5:00 AM)
  - Warning thresholds (75% / 90% or 60% / 85%) and blocking threshold (100%)
  - Temporary pause (5 / 10 / 15 / 30 min)
  - **Mode A – App Blocking**: blocks the whole app when its limit is reached
  - **Mode B – Short Video Blocking**: keeps normal YouTube/Instagram usable while interrupting Shorts/Reels via `GLOBAL_ACTION_BACK` + restriction screen, with optional whole-app fallback when detection is unreliable
  - Permanently exempts emergency calling, dialers, System UI, Settings, launchers, and ReelGuard itself
- **Keystore-Backed PIN Protection**:
  - 4–6 digit PIN salted & hashed with `PBKDF2WithHmacSHA256` (120,000 iterations)
  - Encrypted with an **Android Keystore AES-256-GCM** master key before persisting in DataStore (plaintext PIN is never stored or logged)
  - Configurable intentional-pause cooldown countdown before override entry unlocks
  - Configurable override grant duration and max overrides per day
  - **Trusted Person's PIN** (must differ from primary PIN) for stronger accountability
  - **Locked Mode** requiring PIN before changing limits, pausing blocking, or turning off protection
  - Full audit trail of warnings, blocks, overrides, denied attempts, and bypass requests
- **Notifications & Discipline Reports**:
  - Deduplicated 75% / 90% warnings and limit-reached alerts
  - Configurable continuous scrolling break reminders
  - Daily evening discipline report via `WorkManager`
- **All 12 Material 3 Dark-Theme Screens**:
  1. Welcome & Onboarding
  2. Permission Setup Wizard
  3. Home Dashboard
  4. App Usage Analytics
  5. Shorts/Reels Tracking (with manual log)
  6. Daily Limit Configuration
  7. PIN Security
  8. Full-Screen Blocking / Restriction Activity (plus optional overlay fallback)
  9. Usage History & Audit Trail
  10. Weekly & Monthly Statistics (Canvas bar charts + baseline comparison)
  11. Settings, Permission Status, Offline Privacy & Local JSON Export
  12. Digital Discipline Streak (28-day heatmap & milestones)

---

## Architecture

```
com.reelguard.app
├── core/
│   ├── model/         # Domain models, enums, rule IDs, permission snapshots
│   ├── time/          # DateResetCalculator (custom reset hour, weekday/weekend)
│   ├── tracking/      # TrackedApps, ShortVideoDetector, LimitEngine, StreakCalculator
│   └── security/      # PinHasher (PBKDF2), KeystoreCipher (AES-GCM), PinManager
├── data/
│   ├── db/            # Room entities, ReelGuardDao, ReelGuardDatabase
│   ├── prefs/         # DataStore PreferencesRepository
│   ├── usage/         # PermissionHelper & UsageStatsRepository (queryEvents)
│   └── repository/    # ReelGuardRepository (single source of truth)
├── service/
│   ├── ReelGuardAccessibilityService.kt  # Event-driven detection & blocking
│   ├── OverlayBlocker.kt                 # Optional SYSTEM_ALERT_WINDOW fallback
│   ├── MonitorForegroundService.kt       # Optional 60s low-power sync monitor
│   ├── NotificationHelper.kt             # Channels & deduplicated alerts
│   ├── DailyReportWorker.kt              # WorkManager daily snapshot & report
│   └── BootReceiver.kt                   # Reschedule reports after reboot
└── ui/
    ├── theme/         # Obsidian Material 3 dark color scheme & typography
    ├── components/    # Gauges, progress bars, PIN keypad, Canvas bar charts
    ├── navigation/    # Compose Navigation graph & bottom bar
    ├── screens/       # All 12 screens including BlockingActivity
    └── MainViewModel.kt
```

### Android Requirements
- **Minimum SDK**: Android 10 (API 29)
- **Compile / Target SDK**: Android 15 (API 35)
- **JDK**: 17+ (built with OpenJDK 21)

---

## Android Permissions & Rationale

| Permission | Required? | Purpose |
|---|---|---|
| `PACKAGE_USAGE_STATS` | Yes (core) | Reads foreground app usage and app open counts from `UsageStatsManager`. |
| Accessibility Service (`BIND_ACCESSIBILITY_SERVICE`) | Yes (core blocking) | Detects active app switches and Shorts/Reels UI signals to estimate sessions and enforce limits. |
| `POST_NOTIFICATIONS` | Recommended | Sends 75%/90% warnings, limit alerts, scrolling break reminders, and daily reports. |
| `SYSTEM_ALERT_WINDOW` | Optional | Lightweight overlay banner backup on OEM ROMs that delay background activity launches. |
| `RECEIVE_BOOT_COMPLETED` | Automatic | Restores scheduled daily report worker and optional monitor after reboot. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Optional | Used **only** if the user manually enables "Optional foreground monitor" in Settings. |
| `INTERNET` | **Not requested** | Guarantees strictly offline operation. |

---

## Building the APK

### Prerequisites
- JDK 17 or 21
- Android SDK with Platform 35 and Build Tools 35.0.0
- Gradle 8.8+ (configured via `local.properties` pointing to your SDK directory)

### Build & Test Commands
ReelGuard provides two Gradle product flavors:
- **`full`** (`com.reelguard.app`) — Includes `AccessibilityService` + optional overlay for automatic Shorts/Reels detection and blocking.
- **`lite`** (`com.reelguard.app.lite`) — Excludes `AccessibilityService` and `SYSTEM_ALERT_WINDOW` so sideloading works cleanly with **Google Play Protect** Enhanced Fraud Protection ON (tracks app-level usage, limits, alerts, PIN security, streaks, stats, and manual Shorts/Reels logs).

```bash
# Run JVM unit tests for both flavors
gradle --no-daemon testFullDebugUnitTest testLiteDebugUnitTest

# Build Full debug APK
gradle --no-daemon assembleFullDebug

# Build Lite (Play Protect-friendly) debug APK
gradle --no-daemon assembleLiteDebug
```

The built debug APKs are located at:
```
app/build/outputs/apk/full/debug/app-full-debug.apk
app/build/outputs/apk/lite/debug/app-lite-debug.apk
```

### Installing via ADB
```bash
adb install -r app/build/outputs/apk/full/debug/app-full-debug.apk
# Or install the Play Protect-friendly Lite edition:
adb install -r app/build/outputs/apk/lite/debug/app-lite-debug.apk
```

On **Android 13+**, sideloaded APKs show a **"Restricted setting"** prompt when enabling Accessibility. To grant it:
1. Open **Settings → Apps → ReelGuard**
2. Tap the **⋮** menu (top right) → **Allow restricted settings**
3. Return to **Settings → Accessibility → ReelGuard Discipline Monitor** and enable it.

---

## Known Limitations & Honest Notes

1. **No Exact Short-Video API**: Android does not expose playback APIs or exact counts for YouTube Shorts or Instagram Reels. Video counts and transitions are **best-effort estimates** derived from Accessibility node IDs, window class names, visible labels, and debounced scroll events.
2. **Third-Party App UI Changes**: YouTube and Instagram frequently rename view IDs across releases. If Shorts/Reels detection becomes unreliable on a newer version, enable **"Fallback to whole-app blocking"** in Settings or per-rule in Daily Limits, and use the **Manual Log** button on the Shorts & Reels screen.
3. **Not Impossible to Bypass**: No standard user-installed Android app can prevent a determined user from disabling Accessibility/Usage permissions in Android Settings, force-stopping the app, clearing app storage, or uninstalling the APK. Using **Trusted Person's PIN** + **Locked Mode** raises friction, but OS-level Device Admin/MDM or parental controls are required for tamper-proof enforcement.
4. **OEM Background Restrictions**: Some manufacturers (Xiaomi, Oppo, Vivo, Samsung) aggressively kill background services. If you notice tracking delays, disable battery optimization for ReelGuard or enable the optional low-power foreground monitor in Settings.
5. **Emulator Availability**: This build environment did not include an Android emulator or system image, so automated verification ran via JVM unit tests, APK build, manifest/permission checks, and packaging validation.

---

## How to Test Real Shorts / Reels Detection

1. Install `app-debug.apk` on a physical Android 10+ device (or an emulator with Play Store apps signed in).
2. Complete **Onboarding** and grant **Usage Access** + **Accessibility Service** + **Notifications**.
3. Open **Daily Limits** and temporarily set **YouTube Shorts** or **Instagram Reels** to a short limit (e.g., 5 minutes), or use **Manual Log** on the **Shorts & Reels** screen to simulate reaching the limit immediately.
4. Open **YouTube**, tap the **Shorts** tab, and swipe through several videos (waiting ≥2.5 seconds between swipes).
5. Return to **ReelGuard → Shorts & Reels**: confirm a session appears with duration, signal source (e.g., `viewId:reel_player_page_container`), confidence badge, and estimated video count.
6. Confirm **Mode B** interrupts Shorts via Back + full-screen `BlockingActivity` once the limit is reached while allowing normal YouTube Home/long-form videos.
7. Test **PIN Override**: configure a 4–6 digit PIN in **Security**, trigger a block, wait out the cooldown countdown, enter the wrong PIN (confirm logged as `OVERRIDE_DENIED`), then enter the correct PIN (confirm logged as `OVERRIDE_GRANTED`).
8. **Persistence & Reset Test**: force-stop ReelGuard and reopen — confirm today's usage, sessions, and events remain intact. Set the daily reset time to a future hour/minute or change the device date to verify rollover snapshots.
9. **Permission Revocation Test**: disable Usage Access or Accessibility in Android Settings, reopen ReelGuard, and confirm the yellow warning banner appears gracefully without crashing.
