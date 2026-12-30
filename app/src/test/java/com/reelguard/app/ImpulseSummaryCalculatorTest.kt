package com.reelguard.app

import com.reelguard.app.core.model.RestrictionEventType
import com.reelguard.app.core.tracking.ImpulseSummaryCalculator
import com.reelguard.app.core.tracking.TrackedApps
import org.junit.Assert.assertEquals
import org.junit.Test

class ImpulseSummaryCalculatorTest {

    private val calc = ImpulseSummaryCalculator(clusterWindowMs = 10 * 60_000L)
    private val baseMs = 1_750_000_000_000L

    private fun ev(
        day: String,
        offsetMin: Long,
        pkg: String,
        type: RestrictionEventType,
        used: Int = 35,
        limit: Int = 30
    ) = ImpulseSummaryCalculator.EventInput(
        dayKey = day,
        timestampMs = baseMs + offsetMin * 60_000L,
        ruleId = "rule_$pkg",
        packageName = pkg,
        eventType = type.name,
        durationUsedMin = used,
        limitMin = limit
    )

    @Test
    fun `empty event list produces zero summary`() {
        val res = calc.summarize(emptyList())
        assertEquals(0, res.totalBlockedAttempts)
        assertEquals(0, res.totalResistedImpulses)
        assertEquals(0, res.estSavedMinMinutes)
        assertEquals(0, res.estSavedMaxMinutes)
        assertEquals("0m", calc.formatMinuteRange(0, 0))
    }

    @Test
    fun `rapid retries within 10 minutes collapse into one resisted impulse`() {
        val events = listOf(
            ev("2026-12-30", 0, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 1, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 3, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 8, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED)
        )
        val res = calc.summarize(events, minMinutesPerImpulse = 10, maxMinutesPerImpulse = 15)
        assertEquals(4, res.totalBlockedAttempts)
        assertEquals(1, res.totalResistedImpulses)
        assertEquals(10, res.estSavedMinMinutes)
        assertEquals(15, res.estSavedMaxMinutes)
        assertEquals("~10m–15m", calc.formatMinuteRange(res.estSavedMinMinutes, res.estSavedMaxMinutes))
    }

    @Test
    fun `attempts separated by more than 10 minutes count as separate impulses`() {
        val events = listOf(
            ev("2026-12-30", 0, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 2, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 25, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 50, TrackedApps.YOUTUBE, RestrictionEventType.TEMP_BACK_BLOCK),
            ev("2026-12-30", 70, TrackedApps.YOUTUBE, RestrictionEventType.BLOCK_TRIGGERED)
        )
        val res = calc.summarize(events, minMinutesPerImpulse = 10, maxMinutesPerImpulse = 15)
        assertEquals(5, res.totalBlockedAttempts)
        assertEquals(4, res.totalResistedImpulses)
        assertEquals(40, res.estSavedMinMinutes)
        assertEquals(60, res.estSavedMaxMinutes)
        assertEquals("~40m–1h", calc.formatMinuteRange(res.estSavedMinMinutes, res.estSavedMaxMinutes))
    }

    @Test
    fun `override granted during impulse window cancels resisted credit`() {
        val events = listOf(
            ev("2026-12-30", 0, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 2, TrackedApps.INSTAGRAM, RestrictionEventType.OVERRIDE_GRANTED),
            // Later separate episode with no override -> counted
            ev("2026-12-30", 40, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED)
        )
        val res = calc.summarize(events, minMinutesPerImpulse = 10, maxMinutesPerImpulse = 15)
        assertEquals(2, res.totalBlockedAttempts)
        assertEquals(1, res.totalResistedImpulses)
        assertEquals(1, res.totalOverridesGranted)
        assertEquals(10, res.estSavedMinMinutes)
        assertEquals(15, res.estSavedMaxMinutes)
    }

    @Test
    fun `warnings and limit reached are counted without inflating time saved`() {
        val events = listOf(
            ev("2026-12-30", 0, TrackedApps.INSTAGRAM, RestrictionEventType.WARNING_75),
            ev("2026-12-30", 10, TrackedApps.INSTAGRAM, RestrictionEventType.WARNING_90),
            ev("2026-12-30", 15, TrackedApps.INSTAGRAM, RestrictionEventType.LIMIT_REACHED),
            ev("2026-12-30", 16, TrackedApps.INSTAGRAM, RestrictionEventType.BLOCK_TRIGGERED)
        )
        val res = calc.summarize(events, minMinutesPerImpulse = 10, maxMinutesPerImpulse = 15)
        assertEquals(2, res.totalWarnings)
        assertEquals(1, res.totalBlockedAttempts)
        assertEquals(1, res.totalResistedImpulses)
        assertEquals(10, res.estSavedMinMinutes)
        assertEquals(15, res.estSavedMaxMinutes)
        assertEquals("Instagram", res.appDaySummaries.first().appLabel)
    }

    @Test
    fun `custom session range updates estimate accurately`() {
        val events = listOf(
            ev("2026-12-30", 0, TrackedApps.YOUTUBE, RestrictionEventType.BLOCK_TRIGGERED),
            ev("2026-12-30", 30, TrackedApps.YOUTUBE, RestrictionEventType.BLOCK_TRIGGERED)
        )
        val res = calc.summarize(events, minMinutesPerImpulse = 15, maxMinutesPerImpulse = 20)
        assertEquals(30, res.estSavedMinMinutes)
        assertEquals(40, res.estSavedMaxMinutes)
    }
}
