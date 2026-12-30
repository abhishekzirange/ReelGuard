package com.reelguard.app.core.tracking

import com.reelguard.app.core.model.RestrictionEventType

/**
 * Pure domain calculator that turns noisy raw restriction events into honest,
 * human-readable summaries and conservative "Est. time saved" ranges.
 *
 * Anti-inflation rule:
 * Rapid repeated taps on the same blocked app within [clusterWindowMs] (default 10 min)
 * are grouped into ONE impulse episode so 5 frantic retries don't pretend to save 75 minutes.
 * If an OVERRIDE_GRANTED occurs within that episode window, that episode is NOT counted
 * as resisted.
 */
class ImpulseSummaryCalculator(
    private val clusterWindowMs: Long = 10 * 60_000L
) {
    data class EventInput(
        val dayKey: String,
        val timestampMs: Long,
        val ruleId: String,
        val packageName: String,
        val eventType: String,
        val durationUsedMin: Int,
        val limitMin: Int,
        val usedTrustedPin: Boolean = false
    )

    data class AppDaySummary(
        val dayKey: String,
        val packageName: String,
        val appLabel: String,
        val totalBlockedAttempts: Int,
        val resistedImpulses: Int,
        val warningCount: Int,
        val limitReachedCount: Int,
        val overrideGrantedCount: Int,
        val overrideDeniedCount: Int,
        val firstTimestampMs: Long,
        val lastTimestampMs: Long,
        val estSavedMinMinutes: Int,
        val estSavedMaxMinutes: Int,
        val maxUsedMin: Int,
        val limitMin: Int
    )

    data class OverallSummary(
        val totalBlockedAttempts: Int,
        val totalResistedImpulses: Int,
        val totalWarnings: Int,
        val totalOverridesGranted: Int,
        val totalOverridesDenied: Int,
        val estSavedMinMinutes: Int,
        val estSavedMaxMinutes: Int,
        val minMinutesPerImpulse: Int,
        val maxMinutesPerImpulse: Int,
        val appDaySummaries: List<AppDaySummary>
    )

    fun summarize(
        events: List<EventInput>,
        minMinutesPerImpulse: Int = 10,
        maxMinutesPerImpulse: Int = 15,
        labelResolver: (String) -> String = ::defaultLabel
    ): OverallSummary {
        val safeMin = minMinutesPerImpulse.coerceIn(1, 60)
        val safeMax = maxMinutesPerImpulse.coerceAtLeast(safeMin).coerceAtMost(90)

        if (events.isEmpty()) {
            return OverallSummary(
                totalBlockedAttempts = 0,
                totalResistedImpulses = 0,
                totalWarnings = 0,
                totalOverridesGranted = 0,
                totalOverridesDenied = 0,
                estSavedMinMinutes = 0,
                estSavedMaxMinutes = 0,
                minMinutesPerImpulse = safeMin,
                maxMinutesPerImpulse = safeMax,
                appDaySummaries = emptyList()
            )
        }

        val grouped = events
            .filter { it.packageName.isNotBlank() && it.packageName != "all" }
            .groupBy { it.dayKey to it.packageName }

        val summaries = grouped.map { (key, list) ->
            val (dayKey, pkg) = key
            val sorted = list.sortedBy { it.timestampMs }

            val blockEvents = sorted.filter {
                it.eventType == RestrictionEventType.BLOCK_TRIGGERED.name ||
                    it.eventType == RestrictionEventType.TEMP_BACK_BLOCK.name
            }
            val overrideEvents = sorted.filter { it.eventType == RestrictionEventType.OVERRIDE_GRANTED.name }
            val overrideDenied = sorted.count { it.eventType == RestrictionEventType.OVERRIDE_DENIED.name }
            val warnings = sorted.count {
                it.eventType == RestrictionEventType.WARNING_75.name ||
                    it.eventType == RestrictionEventType.WARNING_90.name
            }
            val limitReached = sorted.count { it.eventType == RestrictionEventType.LIMIT_REACHED.name }

            val resistedImpulses = countResistedEpisodes(blockEvents, overrideEvents)

            AppDaySummary(
                dayKey = dayKey,
                packageName = pkg,
                appLabel = labelResolver(pkg),
                totalBlockedAttempts = blockEvents.size,
                resistedImpulses = resistedImpulses,
                warningCount = warnings,
                limitReachedCount = limitReached,
                overrideGrantedCount = overrideEvents.size,
                overrideDeniedCount = overrideDenied,
                firstTimestampMs = sorted.first().timestampMs,
                lastTimestampMs = sorted.last().timestampMs,
                estSavedMinMinutes = resistedImpulses * safeMin,
                estSavedMaxMinutes = resistedImpulses * safeMax,
                maxUsedMin = sorted.maxOfOrNull { it.durationUsedMin } ?: 0,
                limitMin = sorted.lastOrNull { it.limitMin > 0 }?.limitMin ?: 0
            )
        }.sortedWith(
            compareByDescending<AppDaySummary> { it.dayKey }
                .thenByDescending { it.resistedImpulses }
                .thenByDescending { it.totalBlockedAttempts }
                .thenByDescending { it.lastTimestampMs }
        )

        val totalBlocks = summaries.sumOf { it.totalBlockedAttempts }
        val totalResisted = summaries.sumOf { it.resistedImpulses }
        val totalWarnings = summaries.sumOf { it.warningCount }
        val totalOverrides = summaries.sumOf { it.overrideGrantedCount }
        val totalDenied = summaries.sumOf { it.overrideDeniedCount }

        return OverallSummary(
            totalBlockedAttempts = totalBlocks,
            totalResistedImpulses = totalResisted,
            totalWarnings = totalWarnings,
            totalOverridesGranted = totalOverrides,
            totalOverridesDenied = totalDenied,
            estSavedMinMinutes = totalResisted * safeMin,
            estSavedMaxMinutes = totalResisted * safeMax,
            minMinutesPerImpulse = safeMin,
            maxMinutesPerImpulse = safeMax,
            appDaySummaries = summaries
        )
    }

    private fun countResistedEpisodes(
        sortedBlocks: List<EventInput>,
        overrideEvents: List<EventInput>
    ): Int {
        if (sortedBlocks.isEmpty()) return 0

        // Cluster consecutive block timestamps into episodes separated by > clusterWindowMs.
        val clusters = mutableListOf<Pair<Long, Long>>()
        var start = sortedBlocks.first().timestampMs
        var end = start

        for (i in 1 until sortedBlocks.size) {
            val ts = sortedBlocks[i].timestampMs
            if (ts - end <= clusterWindowMs) {
                end = ts
            } else {
                clusters.add(start to end)
                start = ts
                end = ts
            }
        }
        clusters.add(start to end)

        // Exclude any episode where the user granted an override during or shortly after the cluster.
        return clusters.count { (clusterStart, clusterEnd) ->
            overrideEvents.none { ov ->
                ov.timestampMs >= clusterStart && ov.timestampMs <= clusterEnd + clusterWindowMs
            }
        }
    }

    fun formatMinuteRange(minMinutes: Int, maxMinutes: Int): String {
        if (minMinutes <= 0 && maxMinutes <= 0) return "0m"
        val low = formatMinutesShort(minMinutes)
        val high = formatMinutesShort(maxMinutes)
        return if (low == high) "~$low" else "~$low–$high"
    }

    private fun formatMinutesShort(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    private fun defaultLabel(packageName: String): String {
        TrackedApps.DEFAULT_SOCIAL_PACKAGES[packageName]?.let { return it }
        if (packageName == "device") return "Device Screen Time"
        return packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
    }
}
