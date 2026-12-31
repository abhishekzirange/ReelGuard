package com.reelguard.app

import com.reelguard.app.core.tracking.TrackedApps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrackedAppsTest {

    @Test
    fun indianUpiAndBankingAppsArePermanentlyExempt() {
        val protectedApps = listOf(
            "com.google.android.apps.nbu.paisa.user",
            "com.google.android.apps.walletnfcrel",
            "com.phonepe.app",
            "net.one97.paytm",
            "in.org.npci.upiapp",
            "com.dreamplug.androidapp",
            "com.mobikwik_new",
            "com.freecharge.android",
            "com.naviapp",
            "com.sliceit.android",
            "com.csam.icici.bank.imobile",
            "com.snapwork.hdfc",
            "com.sbi.lotusintouch",
            "com.sbi.SBIFreedomPlus",
            "com.axis.mobile",
            "com.msf.kbank.mobile",
            "com.fss.pnbpsp",
            "com.bob.app",
            "com.idfcbank.mb"
        )
        protectedApps.forEach { pkg ->
            assertTrue("Expected payment/banking app to be exempt: $pkg", TrackedApps.isExemptPackage(pkg))
        }
    }

    @Test
    fun systemEmergencyAndPaceholdPackagesAreExempt() {
        assertTrue(TrackedApps.isExemptPackage("com.android.phone"))
        assertTrue(TrackedApps.isExemptPackage("com.google.android.dialer"))
        assertTrue(TrackedApps.isExemptPackage("com.android.settings"))
        assertTrue(TrackedApps.isExemptPackage("com.pacehold.app"))
        assertTrue(TrackedApps.isExemptPackage("com.pacehold.app.lite"))
        assertTrue(TrackedApps.isExemptPackage("com.example.launcher", setOf("com.example.launcher")))
    }

    @Test
    fun socialAndShortVideoAppsAreNotExempt() {
        assertFalse(TrackedApps.isExemptPackage(TrackedApps.YOUTUBE))
        assertFalse(TrackedApps.isExemptPackage(TrackedApps.INSTAGRAM))
        assertFalse(TrackedApps.isExemptPackage(TrackedApps.FACEBOOK))
        assertFalse(TrackedApps.isExemptPackage(TrackedApps.REDDIT))
    }
}
