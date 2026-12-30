# Pacehold — Keystore Signing, Architecture & Permissions Guide

> **Beginner-friendly reference** covering:
> 1. What a **keystore** and **local signing** are (and step-by-step how to sign your `.aab` for Google Play)
> 2. **Pacehold's Architecture** (how every piece connects, offline-first)
> 3. **Every Permission Pacehold Needs** (and why)
> 4. **Can you grant all permissions in one go?** (Honest Android rules for Play Store users vs. your own test phone via `adb`)

---

## Part 1: What Is a Keystore & Local Signing?

### Simple Analogy
Think of a **keystore** as your app's **digital passport + wax seal** saved in a password-protected file (`.jks` or `.keystore`) on your computer.

- When you run a **debug build**, Android Studio temporarily stamps your APK with a generic fake test signature (`Android Debug`) — anyone can generate the same kind of debug key.
- **Google Play will NOT accept debug-signed apps.** It requires your own private **Release Signature (Upload Key)** to prove:
  1. **Identity:** Every future update (`v1.0.1`, `v1.1.0`, `v2.0.0`) really came from **you** and not an attacker trying to hijack `com.pacehold.app`.
  2. **Integrity:** Nobody tampered with your `.aab` or `.apk` after you built it.

### Upload Key vs. Google Play App Signing
Modern Google Play uses **two keys** (this is good news for indie developers!):
- **Your Upload Key (`.jks` file on your PC):** You keep this private and use it to sign every `.aab` you upload to Play Console.
- **Google's App Signing Key (stored securely by Google Play):** Google verifies your Upload Key, then re-signs the app delivered to users' phones.
  - *Bonus:* If you ever lose your Upload Key, you can ask Google Play Support to reset your Upload Key — *still, back it up carefully so you never have to!*

### Why We Did NOT Generate a Keystore Inside the Cloud VM
A release keystore is a permanent secret. Best security practice is to **create and store it only on your own computer** (plus an offline encrypted backup like a password manager or USB drive). **Never commit `.jks` or `.keystore` files to GitHub.** *(Your `.gitignore` already blocks `*.jks` and `*.keystore`!)*

### Step-by-Step: Generate Your Keystore & Sign `Pacehold` Locally

#### Option A: Easiest (Android Studio GUI)
1. Open the cloned **Pacehold** project in Android Studio.
2. Menu: **Build → Generate Signed App Bundle / APK…**
3. Select **Android App Bundle** (`.aab`) → **Next**.
4. Under *Key store path*, click **Create new…**:
   - **Path:** e.g. `C:\Users\You\keys\pacehold-upload.jks` *(outside the repo folder!)*
   - **Password:** strong password (save in a password manager!)
   - **Alias:** `pacehold-upload`
   - **Key password:** same or separate strong password
   - **Validity (years):** `25` or `30`
   - **First and Last Name:** `Abhishek Zirange`
5. Choose build variant: **`fullRelease`** (or **`liteRelease`**) → **Create**.
6. Upload the generated `.aab` to **Google Play Console**.

#### Option B: Command Line (Sign the Unsigned `.aab` You Already Have on Drive)
Requires JDK (`keytool` and `jarsigner`, included with Java 17/21):

```bash
# 1. Create your private upload keystore ONCE (keep this file forever!)
keytool -genkeypair -v \
  -keystore pacehold-upload.jks \
  -keyalg RSA -keysize 2048 -validity 10000 \
  -alias pacehold-upload

# 2. Sign the unsigned .aab bundle downloaded from Google Drive
jarsigner -verbose -sigalg SHA256withRSA -digestalg SHA-256 \
  -keystore pacehold-upload.jks \
  Pacehold-Full-v1.0.0-release-unsigned.aab \
  pacehold-upload

# 3. Verify the signature is valid
jarsigner -verify -verbose -certs Pacehold-Full-v1.0.0-release-unsigned.aab

# 4. Rename for clarity and upload to Google Play Console
mv Pacehold-Full-v1.0.0-release-unsigned.aab Pacehold-Full-v1.0.0-signed.aab
```

> **If you sign an `.apk` directly (for sideload testing):** use `zipalign` + `apksigner` from Android Build Tools (`apksigner sign --ks pacehold-upload.jks ...`), because Play Console uses `.aab` (`jarsigner`) while Android device installs check APK Signature Scheme v2/v3 (`apksigner`).

### Backup Rule (Critical)
Store **all 4 items** in a password manager (Bitwarden, 1Password, or offline encrypted USB):
1. `pacehold-upload.jks` file
2. Keystore password
3. Key alias (`pacehold-upload`)
4. Key password

---

## Part 2: Pacehold Architecture (High-Level)

Pacehold is a **100% offline, single-module native Android app** (`minSdk 29` / Android 10, `compileSdk` & `targetSdk 36` / Android 16).

```text
┌────────────────────────────────────────────────────────────────────┐
│  UI Layer — Jetpack Compose + Material 3 (Calm Obsidian Theme)     │
│  12 Screens: Onboarding · Permissions (Prominent Disclosure) ·     │
│  Dashboard · Analytics · Shorts/Reels · Daily Limits · PIN Lock ·  │
│  BlockingActivity (Breathing Ring) · History · Stats · Settings ·  │
│  Discipline Streak                                                 │
└──────────────────────────────┬─────────────────────────────────────┘
                               │ StateFlow / UI Actions
┌──────────────────────────────▼─────────────────────────────────────┐
│  ViewModel — MainViewModel                                         │
└──────────────────────────────┬─────────────────────────────────────┘
                               │
┌──────────────────────────────▼─────────────────────────────────────┐
│  Repository & Domain Engines (Pure, Unit-Tested Logic)             │
│  • ReelGuardRepository (single source of truth)                    │
│  • DateResetCalculator (custom reset hour, weekday/weekend)        │
│  • LimitEngine (75%/90% warn, 100% block, Mode A/B, exemptions)    │
│  • ShortVideoDetector (heuristic UI signals + scroll debouncing)   │
│  • StreakCalculator (28-day heatmap, longest streak, time saved)   │
│  • PinManager + PinHasher (PBKDF2-SHA256) + KeystoreCipher (GCM)   │
└───────────┬──────────────────────────┬─────────────────────────────┘
            │                          │
┌───────────▼──────────────┐  ┌────────▼─────────────────────────────┐
│  Local Persistence       │  │  Android OS Integrations             │
│  • Room DB               │  │  • UsageStatsManager (queryEvents)   │
│    (pacehold_local.db)   │  │  • ReelGuardAccessibilityService     │
│  • DataStore             │  │    (Full flavor ONLY; stripped in    │
│    (pacehold_prefs)      │  │     Lite via tools:node="remove")    │
│  • AndroidKeyStore       │  │  • OverlayBlocker (Full ONLY, opt.)  │
│    (AES-256-GCM master)  │  │  • MonitorForegroundService (opt-in) │
│  • ZERO INTERNET / cloud │  │  • DailyReportWorker (WorkManager)   │
└──────────────────────────┘  └──────────────────────────────────────┘
```

### Gradle Product Flavors
| Flavor | `applicationId` | Accessibility & Overlay |
|---|---|---|
| `full` | `com.pacehold.app` | Included — automatic Shorts/Reels detection & smart Mode A/B blocking |
| `lite` | `com.pacehold.app.lite` | Removed at manifest merge — Play Protect-safe sideloading; app-level tracking & manual Shorts/Reels log |

### Note on `namespace` vs. `applicationId`
- **`applicationId`** = `com.pacehold.app` (full) / `com.pacehold.app.lite` (lite) — this is the public app identity on Android & Google Play.
- **Internal Kotlin `namespace`** = `com.reelguard.app` — kept unchanged intentionally so the tested codebase didn't suffer risky 60-file import churn. Users never see this on their phone or Play Store.

---

## Part 3: Permissions Pacehold Needs (And Why)

| Permission / Service | Full | Lite | User Action Needed? | Why It's Needed |
|---|---|---|---|---|
| `PACKAGE_USAGE_STATS` | Yes | Yes | Toggle in **Usage Access** | Reads foreground app durations & app open counts from `UsageStatsManager`. |
| `BIND_ACCESSIBILITY_SERVICE` | Yes | **No** | Prominent Disclosure → toggle in **Accessibility** | Detects foreground app switches & Shorts/Reels UI signals to estimate sessions and enforce limits. *Not* a disability accessibility tool. |
| `POST_NOTIFICATIONS` (Android 13+) | Yes | Yes | Normal popup dialog (**Allow**) | Sends 75%/90% warnings, scrolling break reminders, and evening discipline reports. |
| `SYSTEM_ALERT_WINDOW` | Optional | **No** | Toggle in **Display over other apps** | Optional backup banner if an OEM ROM delays launching `BlockingActivity`. |
| `FOREGROUND_SERVICE` + `SPECIAL_USE` | Opt-in | Opt-in | Automatic (runs only if toggled ON in Settings) | Optional low-power 60s background sync for Lite users or aggressive OEM ROMs. |
| `RECEIVE_BOOT_COMPLETED` | Yes | Yes | Automatic (no prompt) | Restores daily report worker & optional monitor after phone restart. |
| `WAKE_LOCK`, `ACCESS_NETWORK_STATE` | Transitive | Transitive | Automatic | Merged by `androidx.work:work-runtime-ktx`; cannot open network sockets without `INTERNET`. |
| **`INTERNET`** | **NO** | **NO** | N/A | Deliberately absent — **verified offline-only**. |

---

## Part 4: Can We Install or Grant All Permissions in One Go?

### Short Honest Answer: **NO for normal Google Play users — YES for your own test phone via USB + ADB.**

#### Why Normal Apps Cannot Bypass Settings Screens
Android intentionally prevents any app from silently granting itself **Usage Access**, **Accessibility Service**, or **Overlay** permissions in one tap — otherwise malware could spy on screens, read OTPs, and hijack banking apps.

Even apps like **Regain**, **AppBlock**, **NoScroll**, and **one sec** must send users into Android Settings one permission at a time.

#### What Reduces the Friction for Real Users?
1. **Publishing on Google Play:** Eliminates the extra Android 13+ **"Restricted setting"** detour (*App Info → ⋮ → Allow restricted settings*) that only hits sideloaded APKs!
2. **Choosing `Pacehold Lite`:** Removes Accessibility & Overlay completely — users only grant **Notifications** (normal popup) + **Usage Access** (1 Settings toggle).
3. **Clear Guided Wizard (Already Built):** Pacehold guides users through each toggle cleanly with explanations, prominent disclosure, and returns them automatically on `ON_RESUME`.

#### One-Go Setup for *YOUR OWN* Phone (USB + ADB Developer Command)
When installing/testing on **your own Android phone** connected to a PC with USB debugging ON, you can install and grant **everything in one script**:

**For `Pacehold Full` (`com.pacehold.app`):**
```bash
# Install the APK
adb install -r Pacehold-Full-v1.0.0-debug.apk

# Grant Usage Access, Notifications, and Overlay
adb shell appops set com.pacehold.app GET_USAGE_STATS allow
adb shell pm grant com.pacehold.app android.permission.POST_NOTIFICATIONS
adb shell appops set com.pacehold.app SYSTEM_ALERT_WINDOW allow

# Check existing enabled services first so you don't overwrite them (colon-separate to keep multiple):
adb shell settings get secure enabled_accessibility_services

# Enable Accessibility Service (exact component: <applicationId>/<fullClassName>)
adb shell settings put secure enabled_accessibility_services com.pacehold.app/com.reelguard.app.service.ReelGuardAccessibilityService
adb shell settings put secure accessibility_enabled 1

# Exempt from Doze/battery killing during testing
adb shell dumpsys deviceidle whitelist +com.pacehold.app
```

**For `Pacehold Lite` (`com.pacehold.app.lite`):**
```bash
adb install -r Pacehold-Lite-v1.0.0-debug.apk
adb shell appops set com.pacehold.app.lite GET_USAGE_STATS allow
adb shell pm grant com.pacehold.app.lite android.permission.POST_NOTIFICATIONS
adb shell dumpsys deviceidle whitelist +com.pacehold.app.lite
```

*(Note: On some heavily customized OEM ROMs like MIUI/HyperOS, `appops` or Accessibility commands may require enabling **"USB debugging (Security settings)"** in Developer Options too.)*

#### What About Enterprise MDM / Device Owner?
Technically, Android's `DevicePolicyManager` (Device Owner mode via `adb shell dpm set-device-owner`) allows silent permission grants and uninstall blocking — **but it requires factory-resetting the phone with zero Google accounts signed in**. That's meant for corporate/school devices, **not** consumer Google Play apps.
