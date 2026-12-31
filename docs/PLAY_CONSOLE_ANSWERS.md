# Pacehold — Google Play Console Submission Copy & Declarations

> **Privacy Note:** This file contains your public support email (`abhishekzirange@gmail.com`) only. Your personal mobile phone number is intentionally **not** committed to this public repository. Use your phone number only inside private Google Play Console verification fields (note: if you declare EU Trader Status, Google requires displaying contact details publicly — consider a dedicated business contact if needed).

---

## 1. Store Listing Copy

- **App Name (max 30 chars):** `Pacehold: App Blocker & Limits` (30 chars)
- **Short Description (max 80 chars):** `Stop mindless scrolling with cooldown pauses, PIN locks & offline privacy.` (74 chars)
- **Category:** Productivity *(or Lifestyle)*
- **Developer Support Email:** `abhishekzirange@gmail.com`
- **Privacy Policy URL (once GitHub Pages is enabled):** `https://abhishekzirange.github.io/ReelGuard/privacy.html` *(update path if you rename repo to `Pacehold`)*
- **Website URL:** `https://abhishekzirange.github.io/ReelGuard/`

### Full Description
```text
Take back control of your screen time — without accounts, ads, or cloud tracking.

Built-in timers are too easy to ignore. Pacehold adds real, calm friction right when impulse kicks in: daily limits, intentional cooldown pauses, and Keystore-encrypted PIN locks (including an optional Trusted Person's PIN for serious accountability).

WHY PACEHOLD IS DIFFERENT
• 100% Offline & Verifiable Privacy: Zero INTERNET permission in our manifest. No logins, no analytics SDKs, no ads, and no cloud backups of your habits. Check App Info → Permissions yourself.
• Smart Short-Video & App Limits: Set weekday and weekend limits for YouTube, Instagram, Facebook, Shorts, Reels, and custom apps — plus total social and phone screen-time caps.
• Mode A & Mode B Blocking: Block an entire app once time is up, OR interrupt only Shorts & Reels while keeping normal YouTube videos and Instagram DMs usable (with an optional whole-app fallback if an app update changes screen layout).
• Impulse Cooldown + PIN Protection: Pause and breathe through a configurable countdown before unlocking an override. Cap daily overrides, enable Locked Mode to stop casual rule edits, or let a trusted friend hold a separate PIN.
• Honest Tracking & Habit Insights: View real foreground usage and app opens via Android UsageStatsManager, 7/30-day trends, saved time vs. your baseline, restriction audit history, and a 28-day discipline streak heatmap. Short-video counts are clearly labeled as best-effort estimates, with manual logging anytime.
• Safe by Design: Emergency calling, dialers, System UI, and Settings are permanently exempted.

HONEST LIMITATIONS
Android provides no universal API for exact Shorts/Reels play counts, and standard apps cannot be made impossible to uninstall or disable in Android Settings. Pacehold gives you honest awareness and strong self-chosen friction.

ACCESSIBILITY SERVICE DISCLOSURE (FULL EDITION)
When enabled, Pacehold uses Android's AccessibilityService API strictly on-device to detect active app switches and supported short-video screens so it can enforce your chosen limits and estimate viewing sessions. It is not an accessibility tool for disabilities, never records keystrokes, passwords, DMs, or personal screen content, and zero data leaves your device.
```

---

## 2. Play Console Declarations (Word-for-Word Drafts)

### A. AccessibilityService API Declaration (`com.pacehold.app` Full Edition)
- **Is your app an accessibility tool?** → **No** *(Do NOT select Yes.)*
- **Core functionality explanation:**
```text
Pacehold is an offline digital wellbeing and self-imposed screen time control app. Its core blocking functionality relies on the AccessibilityService API to detect:
1) Foreground window transitions into apps the user explicitly chose to limit.
2) Supported short-video interface signals (view resource IDs, window class names, and vertical scroll events) inside YouTube, Instagram, Facebook, and TikTok so users can limit Shorts/Reels without blocking normal videos or DMs.

When a user's configured daily limit is reached, Pacehold executes GLOBAL_ACTION_BACK (for Mode B short-video-only limits) and/or launches its own cooldown and PIN restriction screen. The service uses minimal least-privilege flags (flagReportViewIds only; no cross-window or gesture injection), and permanently exempts emergency calling, dialers, System UI, Android Settings, and major UPI/banking/payment apps.

Pacehold does not request android.permission.INTERNET, displays a prominent in-app AccessibilityService disclosure with explicit Accept / Not Now consent before opening Android Accessibility Settings, and processes all signals strictly in memory/local Room database on-device without collecting, storing off-device, or sharing personal data.
```
- **Required Video Demo Script (~45–60 seconds, upload as Unlisted YouTube link):**
  1. Launch Pacehold → Onboarding → Permission Setup.
  2. Tap **"Review Disclosure & Enable"** on AccessibilityService API card — pause 3 seconds so the reviewer can read the full Prominent Disclosure modal.
  3. Tap **"Accept & Open Settings"** → toggle ON **Pacehold Focus & Limit Monitor**.
  4. Return to Pacehold → show permission status turned **Granted** → show a short daily limit reached (e.g., YouTube Shorts).
  5. Open YouTube Shorts → show Pacehold interrupting it and displaying the **Calm Obsidian Daily Limit Reached** screen + Return to Home button.

### B. Foreground Service Declaration (`FOREGROUND_SERVICE_SPECIAL_USE`)
- **Subtype value in manifest:** `User-enabled digital wellbeing screen time monitoring and limit enforcement`
- **Justification:**
```text
Pacehold includes an optional, user-initiated foreground monitor (disabled by default in Settings → Monitoring & Fallback) that refreshes local UsageStatsManager totals every 60 seconds and updates a silent ongoing notification showing today's screen time and Shorts/Reels totals. It is intended for users on aggressive OEM battery-managed devices (and Pacehold Lite users without AccessibilityService) where background WorkManager jobs may be deferred. Users can toggle it on or off at any time.
```

### C. Data Safety Form
- **Does your app collect or share any of the required user data types?** → **No**
- **Reason:** Pacehold requests no `INTERNET` permission, has no backend server, no accounts, no ads, and no analytics SDKs. All tracking data remains strictly inside the local Room database on the user's device. *(Update this declaration if you later add Google Play Billing or any network library.)*

### D. Other Required Declarations
- **App Access:** *All functionality is available without special access / no login required.*
- **Ads:** *No, my app does not contain ads.*
- **Content Rating (IARC):** Complete questionnaire honestly → expected **Everyone**.
- **Target Audience:** **13–15, 16–17, 18+** *(avoid selecting under-13 unless complying with Play Families Policy).*
- **Government Apps / News / Health / Financial Features:** *No* (it is a personal productivity / screen-time utility, not a medical/clinical app).

---

## 3. Closed Testing Production Access Draft Answers
*(Use real specifics from your actual 14-day test before submitting!)*
- **How did you recruit testers?** *"Recruited 18–20 friends, students, and Android users via personal network and digital wellbeing communities who used Pacehold daily across multiple OEM devices."*
- **Feedback received & changes made:** Summarize real bug fixes/UI tweaks shipped during your 14-day closed test.
