# Pacehold — Digital Discipline & Screen Time Control

> **Hold your pace. Keep your day.**

Pacehold is an offline-first, native Android application built with **Kotlin**, **Jetpack Compose**, **Material 3** (*Calm Obsidian* design system), **Room**, **DataStore**, `UsageStatsManager`, `AccessibilityService` (Full edition), and **Android Keystore** encryption.

It helps reduce compulsive YouTube Shorts, Instagram Reels, and social media scrolling through real usage tracking, calm cooldown friction, and PIN-protected commitment locks — with **zero ads**, **zero accounts**, and **zero `INTERNET` permission**.

---

## Editions & Package IDs

| Edition | Application ID | Permissions Highlight | Best For |
|---|---|---|---|
| **Full** (`full`) | `com.pacehold.app` | Includes `AccessibilityService` + optional `SYSTEM_ALERT_WINDOW` | Automatic Shorts/Reels detection & smart Mode A / Mode B blocking |
| **Lite** (`lite`) | `com.pacehold.app.lite` | **Excludes** `AccessibilityService` & `SYSTEM_ALERT_WINDOW` | Installing via sideload with **Google Play Protect** ON; app-level tracking, alerts, PIN security, streaks, stats, and manual Shorts/Reels logs |

*(Both editions require **Android 10+ / API 29**, compile & target **Android 16 / API 36**, and declare **zero `INTERNET` permission**.)*

---

## Key Features
- **Real On-Device Tracking (`UsageStatsManager`):** Total screen time, remaining time, Instagram/YouTube/Facebook/other social breakdowns, and open counts persisted locally in Room.
- **Best-Effort Shorts & Reels Detection (`AccessibilityService`, Full edition):** Estimates viewing sessions and scroll transitions using UI signals, clearly labeled as estimates with confidence tags (`HIGH`, `MEDIUM`, `LOW_FALLBACK`, `MANUAL`) + manual logging.
- **Prominent Accessibility Disclosure & OEM Reliability Guide:** Explicit Play-compliant disclosure/consent modal before opening Android Accessibility Settings, plus step-by-step battery setup instructions for Xiaomi/Redmi/POCO, Samsung, OnePlus/Oppo/Realme, and Vivo/iQOO.
- **Daily Limits & Smart Blocking:** Weekday/weekend rules, custom reset hour, 75%/90% warnings, temporary pause, **Mode A (whole-app)** and **Mode B (Shorts/Reels-only)** with whole-app fallback. Emergency calling & core system apps are permanently exempted.
- **Keystore-Backed PIN Protection:** 4–6 digit PIN hashed with salted `PBKDF2WithHmacSHA256` (120,000 iterations), encrypted via `AndroidKeyStore` AES-256-GCM, animated breathing-ring cooldown, override caps, **Trusted Person's PIN**, and **Locked Mode**.
- **Calm Obsidian UI System:** Deep charcoal/obsidian (`#0D1115` / `#141A21`), muted sage-teal accent (`#6CC4AE`), soft terracotta-rose warning/limit accent (`#D16B73`), tabular numerals (`tnum`), and Android 16 edge-to-edge support.
- **Pacehold Pro (Preview Only — Billing Not Yet Enabled):** Honest permanent one-time unlock roadmap (no subscriptions, no ads, no fake countdowns). Planned pricing: ₹199 launch / ₹299 standard (India) · $4.99 launch / $7.99 standard (Global).

---

## Technical Audit Note: `MonitorForegroundService` & Internal Namespace
- **`MonitorForegroundService` retained (opt-in, off by default):** In the Full edition, `AccessibilityService` handles real-time blocking; however, in the **Lite edition** (no Accessibility) and on aggressive OEM ROMs that kill background work, the optional 60-second `MonitorForegroundService` provides the only continuous background `UsageStatsManager` sync & threshold alert path. It remains disabled by default unless the user explicitly enables it in Settings.
- **Internal Kotlin `namespace` vs `applicationId`:** To minimize refactor risk on a tested codebase, `applicationId` is updated to **`com.pacehold.app`** / **`com.pacehold.app.lite`** (the permanent Google Play & Android device identity), while internal Kotlin package/class namespaces (`com.reelguard.app`) remain unchanged for zero-regression stability.

---

## Build & Test Commands

```bash
# Run JVM unit tests across both editions
gradle --no-daemon testFullDebugUnitTest testLiteDebugUnitTest

# Build debug APKs
gradle --no-daemon assembleFullDebug assembleLiteDebug

# Build R8-minified release App Bundles (.aab) & APKs
gradle --no-daemon bundleFullRelease bundleLiteRelease assembleFullRelease assembleLiteRelease
```

---

## Privacy & Play Store Compliance
- Privacy Policy (ready for GitHub Pages): [`docs/privacy.html`](docs/privacy.html)
- **Zero `INTERNET` permission** verified on the final merged manifests via `aapt2 dump permissions`. Note: `work-runtime-ktx` merges `WAKE_LOCK` and `ACCESS_NETWORK_STATE` transitively, which grant no network socket access without `INTERNET`.
- Automatic cloud backup disabled (`android:allowBackup="false"`).
- **Important:** Pacehold is *not* an accessibility tool for disabilities (`isAccessibilityTool` is NOT set). Complete the Play Console **AccessibilityService Declaration Form** and record a short demo video showing the prominent in-app disclosure → Settings consent → core blocking behavior.

---

## Known Limitations
1. Android offers no universal API for exact Shorts/Reels play counts; counts are best-effort estimates.
2. YouTube/Instagram updates can change internal view IDs — use Mode A whole-app fallback and Manual Log if detection degrades.
3. No standard Android app can prevent users from revoking permissions or uninstalling it via system settings.
4. This VM has no connected Android emulator or physical USB device, so physical phone verification of `Pacehold` v1.0.0 must be completed before Play Store production rollout.
