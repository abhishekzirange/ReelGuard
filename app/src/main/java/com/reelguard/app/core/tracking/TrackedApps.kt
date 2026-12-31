package com.reelguard.app.core.tracking

object TrackedApps {
    const val YOUTUBE = "com.google.android.youtube"
    const val INSTAGRAM = "com.instagram.android"
    const val INSTAGRAM_LITE = "com.instagram.lite"
    const val FACEBOOK = "com.facebook.katana"
    const val FACEBOOK_LITE = "com.facebook.lite"
    const val TIKTOK = "com.zhiliaoapp.musically"
    const val TIKTOK_ALT = "com.ss.android.ugc.trill"
    const val SNAPCHAT = "com.snapchat.android"
    const val TWITTER_X = "com.twitter.android"
    const val REDDIT = "com.reddit.frontpage"
    const val THREADS = "com.instagram.barcelona"

    val SHORT_VIDEO_PACKAGES = setOf(
        YOUTUBE,
        INSTAGRAM,
        INSTAGRAM_LITE,
        FACEBOOK,
        FACEBOOK_LITE,
        TIKTOK,
        TIKTOK_ALT
    )

    val DEFAULT_SOCIAL_PACKAGES = mapOf(
        YOUTUBE to "YouTube",
        INSTAGRAM to "Instagram",
        INSTAGRAM_LITE to "Instagram Lite",
        FACEBOOK to "Facebook",
        FACEBOOK_LITE to "Facebook Lite",
        TIKTOK to "TikTok",
        TIKTOK_ALT to "TikTok",
        SNAPCHAT to "Snapchat",
        TWITTER_X to "X (Twitter)",
        REDDIT to "Reddit",
        THREADS to "Threads"
    )

    /**
     * Packages that MUST NEVER be blocked under any circumstance to preserve emergency calling
     * and essential Android functionality.
     */
    private val EMERGENCY_AND_SYSTEM_PREFIXES = listOf(
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.server.telecom",
        "com.android.emergency",
        "com.google.android.apps.safetyhub",
        "com.samsung.android.dialer",
        "com.samsung.android.incallui",
        "com.android.systemui",
        "com.android.settings",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        "com.android.packageinstaller",
        "com.google.android.packageinstaller",
        "com.android.inputmethod",
        "com.google.android.inputmethod",
        "com.samsung.android.honeyboard",
        // Major UPI, payment & banking apps (never inspect or block)
        "com.google.android.apps.nbu.paisa.user", // Google Pay (India)
        "com.google.android.apps.walletnfcrel",   // Google Wallet
        "com.phonepe.app",                        // PhonePe
        "net.one97.paytm",                        // Paytm
        "in.org.npci.upiapp",                     // BHIM UPI
        "com.dreamplug.androidapp",               // CRED
        "com.mobikwik_new",                       // MobiKwik
        "com.freecharge.android",                 // Freecharge
        "com.naviapp",                            // Navi
        "com.sliceit.android",                    // Slice
        "com.csam.icici.bank.imobile",            // ICICI iMobile
        "com.snapwork.hdfc",                      // HDFC Bank
        "com.sbi.lotusintouch",                   // YONO SBI
        "com.sbi.SBIFreedomPlus",                 // YONO Lite SBI
        "com.axis.mobile",                        // Axis Mobile
        "com.msf.kbank.mobile",                   // Kotak Mobile Banking
        "com.fss.pnbpsp",                         // PNB One
        "com.bob.app",                            // bob World
        "com.idfcbank.mb",                        // IDFC FIRST Bank
        "com.pacehold.app",
        "com.pacehold.app.lite",
        "com.reelguard.app"
    )

    fun isExemptPackage(packageName: String, homeLauncherPackages: Set<String> = emptySet()): Boolean {
        if (packageName.isBlank()) return true
        if (packageName in homeLauncherPackages) return true
        return EMERGENCY_AND_SYSTEM_PREFIXES.any { packageName == it || packageName.startsWith("$it.") }
    }

    fun platformDisplayName(packageName: String): String = when (packageName) {
        YOUTUBE -> "YouTube Shorts"
        INSTAGRAM, INSTAGRAM_LITE -> "Instagram Reels"
        FACEBOOK, FACEBOOK_LITE -> "Facebook Reels"
        TIKTOK, TIKTOK_ALT -> "TikTok"
        else -> DEFAULT_SOCIAL_PACKAGES[packageName] ?: packageName
    }
}
