package com.reelguard.app.core.tracking

import com.reelguard.app.core.model.DetectionConfidence
import com.reelguard.app.core.model.ShortVideoMatch
import com.reelguard.app.core.model.ShortVideoSignalInput

/**
 * Best-effort heuristic detector for YouTube Shorts, Instagram Reels, Facebook Reels, and TikTok.
 *
 * IMPORTANT: Android provides no universal API for exact short-video counts or playback state.
 * Signals here are derived from AccessibilityNodeInfo view IDs, class names, and visible labels,
 * which apps may change across updates. Every video count produced is explicitly an estimate.
 */
class ShortVideoDetector(
    private val minTransitionGapMs: Long = 2_200L
) {
    private val youtubeViewIdSignals = listOf(
        "reel_recycler",
        "reel_player_page_container",
        "reel_watch_fragment",
        "shorts_player",
        "shorts_container",
        "reel_player_overlay",
        "reel_pivot_button",
        "reel_progress_bar",
        "shorts_pivot_bar"
    )

    private val youtubeLabelSignals = listOf(
        "like this video",
        "remix this short",
        "subscribe to",
        "comments",
        "shorts"
    )

    private val instagramViewIdSignals = listOf(
        "clips_viewer",
        "clips_viewer_view_pager",
        "clips_video_container",
        "reel_viewer",
        "reels_tray",
        "clips_media_info",
        "clips_ufi_component"
    )

    private val facebookViewIdSignals = listOf(
        "fb_shorts",
        "reels_viewer",
        "short_form_video"
    )

    private val shortVideoNegativeSignals = listOf(
        "editText",
        "search_edit_text",
        "search_box",
        "direct_thread",
        "comment_composer"
    )

    fun analyze(input: ShortVideoSignalInput): ShortVideoMatch {
        val pkg = input.packageName
        if (pkg !in TrackedApps.SHORT_VIDEO_PACKAGES) {
            return ShortVideoMatch(false, pkg, DetectionConfidence.LOW_FALLBACK, "unsupported_app")
        }

        // Dedicated short-video apps (TikTok) are always short-video when in foreground.
        if (pkg == TrackedApps.TIKTOK || pkg == TrackedApps.TIKTOK_ALT) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "TikTok",
                confidence = DetectionConfidence.HIGH,
                matchedSignal = "dedicated_short_video_app"
            )
        }

        val lowerIds = input.viewIds.map { it.lowercase() }
        val lowerTexts = input.textsAndDescriptions.map { it.lowercase().trim() }
        val lowerClass = input.className.lowercase()

        // Avoid misclassifying active DMs/comments/search typing as passive reel watching.
        val isMessagingOrSearch = lowerIds.any { id ->
            id.contains("direct_thread") || id.contains("inbox_search") || id.contains("comment_composer")
        }
        if (isMessagingOrSearch && !lowerIds.any { it.contains("clips_viewer") || it.contains("reel_player") }) {
            return ShortVideoMatch(false, TrackedApps.platformDisplayName(pkg), DetectionConfidence.MEDIUM, "messaging_context")
        }

        return when (pkg) {
            TrackedApps.YOUTUBE -> detectYouTubeShorts(lowerIds, lowerTexts, lowerClass)
            TrackedApps.INSTAGRAM, TrackedApps.INSTAGRAM_LITE -> detectInstagramReels(lowerIds, lowerTexts, lowerClass)
            TrackedApps.FACEBOOK, TrackedApps.FACEBOOK_LITE -> detectFacebookReels(lowerIds, lowerTexts, lowerClass)
            else -> ShortVideoMatch(false, TrackedApps.platformDisplayName(pkg), DetectionConfidence.LOW_FALLBACK, "none")
        }
    }

    private fun detectYouTubeShorts(
        viewIds: List<String>,
        texts: List<String>,
        className: String
    ): ShortVideoMatch {
        val matchedId = viewIds.firstOrNull { id ->
            youtubeViewIdSignals.any { signal -> id.contains(signal) }
        }
        if (matchedId != null) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "YouTube Shorts",
                confidence = DetectionConfidence.HIGH,
                matchedSignal = "viewId:$matchedId"
            )
        }

        if (className.contains("reelwatch") || className.contains("shorts")) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "YouTube Shorts",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "class:$className"
            )
        }

        // Require at least two corroborating UI labels to avoid false positives on Home tab
        // where only the "Shorts" navigation tab button exists.
        val labelHits = youtubeLabelSignals.filter { sig ->
            texts.any { it == sig || it.contains(sig) }
        }
        if (labelHits.size >= 2 && labelHits.contains("remix this short")) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "YouTube Shorts",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "labels:${labelHits.joinToString(",")}"
            )
        }

        return ShortVideoMatch(
            isShortVideoInterface = false,
            platform = "YouTube Shorts",
            confidence = DetectionConfidence.LOW_FALLBACK,
            matchedSignal = "none"
        )
    }

    private fun detectInstagramReels(
        viewIds: List<String>,
        texts: List<String>,
        className: String
    ): ShortVideoMatch {
        val matchedId = viewIds.firstOrNull { id ->
            instagramViewIdSignals.any { signal -> id.contains(signal) }
        }
        if (matchedId != null) {
            // Exclude the top horizontal stories tray on the home feed.
            if (matchedId.contains("reels_tray") && !viewIds.any { it.contains("clips_viewer") || it.contains("reel_viewer") }) {
                return ShortVideoMatch(
                    isShortVideoInterface = false,
                    platform = "Instagram Reels",
                    confidence = DetectionConfidence.MEDIUM,
                    matchedSignal = "excluded_stories_tray"
                )
            }
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Instagram Reels",
                confidence = DetectionConfidence.HIGH,
                matchedSignal = "viewId:$matchedId"
            )
        }

        if (className.contains("clipsviewer") || className.contains("reelviewer")) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Instagram Reels",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "class:$className"
            )
        }

        val hasAudioAndReel = texts.any { it.contains("original audio") } &&
            texts.any { it == "reels" || it.contains("remix") || it.contains("audio") }
        if (hasAudioAndReel) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Instagram Reels",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "labels:original_audio+reels"
            )
        }

        return ShortVideoMatch(
            isShortVideoInterface = false,
            platform = "Instagram Reels",
            confidence = DetectionConfidence.LOW_FALLBACK,
            matchedSignal = "none"
        )
    }

    private fun detectFacebookReels(
        viewIds: List<String>,
        texts: List<String>,
        className: String
    ): ShortVideoMatch {
        val matchedId = viewIds.firstOrNull { id ->
            facebookViewIdSignals.any { signal -> id.contains(signal) }
        }
        if (matchedId != null) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Facebook Reels",
                confidence = DetectionConfidence.HIGH,
                matchedSignal = "viewId:$matchedId"
            )
        }

        if (className.contains("fbshorts") || className.contains("reels")) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Facebook Reels",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "class:$className"
            )
        }

        val hasReelControls = texts.any { it.contains("reels") } && texts.any { it.contains("original audio") || it.contains("follow") }
        if (hasReelControls) {
            return ShortVideoMatch(
                isShortVideoInterface = true,
                platform = "Facebook Reels",
                confidence = DetectionConfidence.MEDIUM,
                matchedSignal = "labels:reels_controls"
            )
        }

        return ShortVideoMatch(
            isShortVideoInterface = false,
            platform = "Facebook Reels",
            confidence = DetectionConfidence.LOW_FALLBACK,
            matchedSignal = "none"
        )
    }

    /**
     * Debounces rapid scroll accessibility events so a single swipe registers as one estimated video transition.
     */
    fun shouldCountVideoTransition(
        lastTransitionMs: Long,
        currentEventMs: Long,
        isCurrentlyInShortVideo: Boolean
    ): Boolean {
        if (!isCurrentlyInShortVideo) return false
        if (lastTransitionMs <= 0L) return true
        return (currentEventMs - lastTransitionMs) >= minTransitionGapMs
    }

    /**
     * Estimates videos when only dwell duration is known (e.g. fallback or manual entry).
     * Uses a conservative ~30 seconds per short video average.
     */
    fun estimateVideosFromDuration(durationMs: Long, avgSecondsPerVideo: Int = 30): Int {
        if (durationMs < 5_000L) return 0
        val avgMs = (avgSecondsPerVideo.coerceAtLeast(10)) * 1_000L
        return (durationMs / avgMs).toInt().coerceAtLeast(1)
    }

    @Suppress("unused")
    private fun containsNegativeSignal(value: String): Boolean {
        val lower = value.lowercase()
        return shortVideoNegativeSignals.any { lower.contains(it.lowercase()) }
    }
}
