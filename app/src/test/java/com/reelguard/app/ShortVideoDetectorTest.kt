package com.reelguard.app

import com.reelguard.app.core.model.DetectionConfidence
import com.reelguard.app.core.model.ShortVideoSignalInput
import com.reelguard.app.core.tracking.ShortVideoDetector
import com.reelguard.app.core.tracking.TrackedApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortVideoDetectorTest {

    private val detector = ShortVideoDetector(minTransitionGapMs = 2_200L)

    @Test
    fun `detects YouTube Shorts player by view id with high confidence`() {
        val match = detector.analyze(
            ShortVideoSignalInput(
                packageName = TrackedApps.YOUTUBE,
                viewIds = listOf("com.google.android.youtube:id/reel_player_page_container")
            )
        )
        assertTrue(match.isShortVideoInterface)
        assertEquals(DetectionConfidence.HIGH, match.confidence)
        assertEquals("YouTube Shorts", match.platform)
    }

    @Test
    fun `does not false positive on YouTube Home tab containing only Shorts button text`() {
        val match = detector.analyze(
            ShortVideoSignalInput(
                packageName = TrackedApps.YOUTUBE,
                textsAndDescriptions = listOf("Home", "Shorts", "Subscriptions", "You")
            )
        )
        assertFalse(match.isShortVideoInterface)
    }

    @Test
    fun `detects Instagram Reels viewer and excludes home stories tray`() {
        val trayOnly = detector.analyze(
            ShortVideoSignalInput(
                packageName = TrackedApps.INSTAGRAM,
                viewIds = listOf("com.instagram.android:id/reels_tray")
            )
        )
        assertFalse(trayOnly.isShortVideoInterface)

        val reelsViewer = detector.analyze(
            ShortVideoSignalInput(
                packageName = TrackedApps.INSTAGRAM,
                viewIds = listOf("com.instagram.android:id/clips_viewer_view_pager")
            )
        )
        assertTrue(reelsViewer.isShortVideoInterface)
        assertEquals(DetectionConfidence.HIGH, reelsViewer.confidence)
    }

    @Test
    fun `excludes Instagram DMs from Reels detection`() {
        val dm = detector.analyze(
            ShortVideoSignalInput(
                packageName = TrackedApps.INSTAGRAM,
                viewIds = listOf("com.instagram.android:id/direct_thread_container"),
                textsAndDescriptions = listOf("Original audio", "Reels")
            )
        )
        assertFalse(dm.isShortVideoInterface)
    }

    @Test
    fun `scroll transition debouncer counts one swipe per minimum gap`() {
        assertTrue(detector.shouldCountVideoTransition(0L, 10_000L, true))
        assertFalse(detector.shouldCountVideoTransition(10_000L, 11_000L, true))
        assertTrue(detector.shouldCountVideoTransition(10_000L, 12_500L, true))
        assertFalse(detector.shouldCountVideoTransition(10_000L, 15_000L, false))
    }

    @Test
    fun `duration based estimate returns reasonable integer count`() {
        assertEquals(0, detector.estimateVideosFromDuration(2_000L))
        assertEquals(2, detector.estimateVideosFromDuration(60_000L))
        assertEquals(10, detector.estimateVideosFromDuration(5 * 60_000L))
    }
}
