package com.reelguard.app

import com.reelguard.app.core.model.BlockingMode
import com.reelguard.app.core.model.LimitStatus
import com.reelguard.app.core.model.RuleIds
import com.reelguard.app.core.tracking.LimitEngine
import com.reelguard.app.core.tracking.TrackedApps
import com.reelguard.app.core.tracking.UsageSnapshotForEval
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LimitEngineTest {

    private val engine = LimitEngine()
    private val now = 1_750_000_000_000L

    private fun usage(
        totalMin: Long = 0,
        socialMin: Long = 0,
        appMins: Map<String, Long> = emptyMap(),
        shortMins: Map<String, Long> = emptyMap()
    ): UsageSnapshotForEval = UsageSnapshotForEval(
        totalScreenMs = totalMin * 60_000L,
        socialTotalMs = socialMin * 60_000L,
        appUsageByPackageMs = appMins.mapValues { it.value * 60_000L },
        shortVideoByPackageMs = shortMins.mapValues { it.value * 60_000L },
        totalShortVideoMs = shortMins.values.sum() * 60_000L
    )

    @Test
    fun `warning thresholds trigger at 75 and 90 percent and block at 100 percent`() {
        val rules = engine.defaultRules().filter { it.ruleId == RuleIds.INSTAGRAM_REELS } // 15m weekday

        val ok = engine.evaluateAll(rules, usage(shortMins = mapOf(TrackedApps.INSTAGRAM to 10)), false, now, 0L).first()
        assertEquals(LimitStatus.OK, ok.status)

        val warn75 = engine.evaluateAll(rules, usage(shortMins = mapOf(TrackedApps.INSTAGRAM to 12)), false, now, 0L).first()
        assertEquals(LimitStatus.WARNING_FIRST, warn75.status)

        val warn90 = engine.evaluateAll(rules, usage(shortMins = mapOf(TrackedApps.INSTAGRAM to 14)), false, now, 0L).first()
        assertEquals(LimitStatus.WARNING_SECOND, warn90.status)

        val blocked = engine.evaluateAll(rules, usage(shortMins = mapOf(TrackedApps.INSTAGRAM to 15)), false, now, 0L).first()
        assertEquals(LimitStatus.LIMIT_REACHED, blocked.status)
        assertEquals(0L, blocked.remainingMs)
    }

    @Test
    fun `weekend limit is used on weekends`() {
        val rules = engine.defaultRules().filter { it.ruleId == RuleIds.YOUTUBE_SHORTS } // 20 weekday / 30 weekend
        val snap = usage(shortMins = mapOf(TrackedApps.YOUTUBE to 22))

        val weekdayEval = engine.evaluateAll(rules, snap, isWeekend = false, now, 0L).first()
        val weekendEval = engine.evaluateAll(rules, snap, isWeekend = true, now, 0L).first()

        assertEquals(LimitStatus.LIMIT_REACHED, weekdayEval.status)
        assertEquals(LimitStatus.OK, weekendEval.status)
        assertEquals(8 * 60_000L, weekendEval.remainingMs)
    }

    @Test
    fun `global pause and rule override suspend blocking`() {
        val rules = engine.defaultRules().filter { it.ruleId == RuleIds.YOUTUBE_SHORTS }
        val snap = usage(shortMins = mapOf(TrackedApps.YOUTUBE to 25))

        val paused = engine.evaluateAll(rules, snap, false, now, pauseUntilEpochMs = now + 60_000L).first()
        assertEquals(LimitStatus.PAUSED, paused.status)

        val overridden = engine.evaluateAll(
            rules, snap, false, now, pauseUntilEpochMs = 0L,
            activeOverrideRules = mapOf(RuleIds.YOUTUBE_SHORTS to now + 60_000L)
        ).first()
        assertEquals(LimitStatus.PAUSED, overridden.status)
    }

    @Test
    fun `mode B blocks only Shorts interface leaving normal YouTube accessible`() {
        val rules = engine.defaultRules()
        val snap = usage(shortMins = mapOf(TrackedApps.YOUTUBE to 22), appMins = mapOf(TrackedApps.YOUTUBE to 25))
        val evals = engine.evaluateAll(rules, snap, false, now, 0L)

        val normalYouTube = engine.decideBlock(
            foregroundPackage = TrackedApps.YOUTUBE,
            isInShortVideoInterface = false,
            evaluations = evals,
            isMonitoredSocialApp = true
        )
        assertFalse(normalYouTube.shouldBlock)

        val shortsScreen = engine.decideBlock(
            foregroundPackage = TrackedApps.YOUTUBE,
            isInShortVideoInterface = true,
            evaluations = evals,
            isMonitoredSocialApp = true
        )
        assertTrue(shortsScreen.shouldBlock)
        assertTrue(shortsScreen.useShortVideoBackOnly)
    }

    @Test
    fun `fallback to whole app blocks normal YouTube when detection is unreliable`() {
        val rules = engine.defaultRules().map {
            if (it.ruleId == RuleIds.YOUTUBE_SHORTS) it.copy(fallbackToWholeApp = true) else it
        }
        val snap = usage(shortMins = mapOf(TrackedApps.YOUTUBE to 22))
        val evals = engine.evaluateAll(rules, snap, false, now, 0L)

        val decision = engine.decideBlock(
            foregroundPackage = TrackedApps.YOUTUBE,
            isInShortVideoInterface = false,
            evaluations = evals,
            isMonitoredSocialApp = true
        )
        assertTrue(decision.shouldBlock)
        assertFalse(decision.useShortVideoBackOnly)
    }

    @Test
    fun `mode A app block triggers even outside short video screen`() {
        val rules = engine.defaultRules().map {
            if (it.ruleId == RuleIds.INSTAGRAM_REELS) it.copy(blockingMode = BlockingMode.APP_BLOCK) else it
        }
        val snap = usage(shortMins = mapOf(TrackedApps.INSTAGRAM to 16))
        val evals = engine.evaluateAll(rules, snap, false, now, 0L)

        val decision = engine.decideBlock(TrackedApps.INSTAGRAM, false, evals, true)
        assertTrue(decision.shouldBlock)
        assertFalse(decision.useShortVideoBackOnly)
    }

    @Test
    fun `emergency dialer and system UI are never blocked even when device limit exceeded`() {
        val rules = engine.defaultRules()
        val snap = usage(totalMin = 400, socialMin = 200)
        val evals = engine.evaluateAll(rules, snap, false, now, 0L)

        assertFalse(engine.decideBlock("com.android.dialer", false, evals, false).shouldBlock)
        assertFalse(engine.decideBlock("com.android.emergency", false, evals, false).shouldBlock)
        assertFalse(engine.decideBlock("com.android.systemui", false, evals, false).shouldBlock)
        assertFalse(engine.decideBlock("com.pacehold.app", false, evals, false).shouldBlock)
        assertFalse(engine.decideBlock("com.pacehold.app.lite", false, evals, false).shouldBlock)
    }
}
