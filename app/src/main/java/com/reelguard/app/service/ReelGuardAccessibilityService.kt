package com.reelguard.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.reelguard.app.ReelGuardApp
import com.reelguard.app.core.model.DetectionConfidence
import com.reelguard.app.core.model.RestrictionEventType
import com.reelguard.app.core.model.ShortVideoSignalInput
import com.reelguard.app.core.tracking.TrackedApps
import com.reelguard.app.data.usage.PermissionHelper
import com.reelguard.app.ui.screens.BlockingActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Event-driven AccessibilityService for:
 *  1) Detecting foreground transitions into monitored apps
 *  2) Best-effort detection of YouTube Shorts / Instagram Reels / Facebook Reels / TikTok
 *  3) Debounced estimation of short-video transitions & session durations persisted in Room
 *  4) Enforcing daily limits (Mode A whole-app blocking or Mode B short-video interruption)
 *
 * Designed for low battery impact: skips exempt/system apps, throttles node scans,
 * and never performs continuous busy polling.
 */
class ReelGuardAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var overlayBlocker: OverlayBlocker

    @Volatile private var currentPackage: String = ""
    @Volatile private var inShortVideo: Boolean = false
    @Volatile private var activeSessionId: Long = 0L
    @Volatile private var activeSessionPkg: String = ""
    @Volatile private var activeSessionStartMs: Long = 0L
    @Volatile private var activeSessionEstVideos: Int = 0
    @Volatile private var lastVideoTransitionMs: Long = 0L
    @Volatile private var lastContentScanMs: Long = 0L
    @Volatile private var lastBlockLaunchMs: Long = 0L
    @Volatile private var lastScrollReminderMs: Long = 0L
    @Volatile private var lastSyncMs: Long = 0L

    private val tickerRunnable = object : Runnable {
        override fun run() {
            if (!inShortVideo || activeSessionId <= 0L) return
            val now = System.currentTimeMillis()
            val durationMs = (now - activeSessionStartMs).coerceAtLeast(0L)
            val app = applicationContext as ReelGuardApp
            scope.launch {
                val repo = app.container.repository
                val estByDuration = repo.shortVideoDetector.estimateVideosFromDuration(durationMs)
                val estVideos = maxOf(activeSessionEstVideos, estByDuration)
                repo.updateShortVideoSession(activeSessionId, now, durationMs, estVideos)

                // Check scrolling break reminder
                val p = repo.prefs.current()
                val intervalMs = p.scrollReminderIntervalMinutes * 60_000L
                if (p.notificationsScrollReminderEnabled &&
                    durationMs >= intervalMs &&
                    (now - lastScrollReminderMs) >= intervalMs
                ) {
                    lastScrollReminderMs = now
                    NotificationHelper.showScrollReminder(
                        this@ReelGuardAccessibilityService,
                        TrackedApps.platformDisplayName(activeSessionPkg),
                        (durationMs / 60_000L).toInt()
                    )
                }

                // Re-evaluate blocking live while the user stays in Shorts/Reels
                checkAndEnforceBlocking(activeSessionPkg, isShortVideoVisible = true, nowMs = now)
            }
            mainHandler.postDelayed(this, 10_000L)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayBlocker = OverlayBlocker(this)
        isServiceConnectedFlag = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return
        val now = System.currentTimeMillis()

        val launchers = PermissionHelper.getHomeLauncherPackages(this)
        // Always close active short-video session & skip checks on system/emergency/ReelGuard screens.
        if (pkg == packageName) {
            closeActiveShortVideoSession(now)
            currentPackage = pkg
            return
        }
        if (TrackedApps.isExemptPackage(pkg, launchers)) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                closeActiveShortVideoSession(now)
                currentPackage = pkg
            }
            return
        }

        val app = applicationContext as ReelGuardApp
        val repo = app.container.repository

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                val packageChanged = pkg != currentPackage
                if (packageChanged) {
                    closeActiveShortVideoSession(now)
                    currentPackage = pkg
                    overlayBlocker.dismiss()
                    // Periodically sync UsageStatsManager (throttled to 15s for battery efficiency)
                    if (now - lastSyncMs >= 15_000L) {
                        lastSyncMs = now
                        scope.launch { repo.syncTodayUsage(now) }
                    }
                }

                val isShortCandidate = pkg in TrackedApps.SHORT_VIDEO_PACKAGES
                val isShortDetected = if (isShortCandidate) {
                    val match = inspectActiveWindow(pkg, event.className?.toString().orEmpty(), false, now)
                    handleShortVideoMatch(pkg, match.isShortVideoInterface, match.platform, match.confidence, match.matchedSignal, now)
                    match.isShortVideoInterface
                } else {
                    false
                }

                scope.launch {
                    checkAndEnforceBlocking(pkg, isShortDetected, now)
                }
            }

            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> {
                if (pkg !in TrackedApps.SHORT_VIDEO_PACKAGES) return
                // Throttle expensive node tree inspections to max once per 1.5s
                if (now - lastContentScanMs < 1_500L) return
                lastContentScanMs = now

                val match = inspectActiveWindow(pkg, event.className?.toString().orEmpty(), false, now)
                handleShortVideoMatch(pkg, match.isShortVideoInterface, match.platform, match.confidence, match.matchedSignal, now)
                if (match.isShortVideoInterface) {
                    scope.launch { checkAndEnforceBlocking(pkg, true, now) }
                }
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (pkg !in TrackedApps.SHORT_VIDEO_PACKAGES) return
                if (!inShortVideo) {
                    val match = inspectActiveWindow(pkg, event.className?.toString().orEmpty(), true, now)
                    if (match.isShortVideoInterface) {
                        handleShortVideoMatch(pkg, true, match.platform, match.confidence, match.matchedSignal, now)
                    }
                    return
                }
                if (repo.shortVideoDetector.shouldCountVideoTransition(lastVideoTransitionMs, now, true)) {
                    lastVideoTransitionMs = now
                    activeSessionEstVideos++
                    val durationMs = (now - activeSessionStartMs).coerceAtLeast(0L)
                    val sid = activeSessionId
                    val est = activeSessionEstVideos
                    if (sid > 0L) {
                        scope.launch { repo.updateShortVideoSession(sid, now, durationMs, est) }
                    }
                }
            }
        }
    }

    private fun inspectActiveWindow(
        pkg: String,
        className: String,
        isScrollEvent: Boolean,
        nowMs: Long
    ): com.reelguard.app.core.model.ShortVideoMatch {
        val root = try {
            rootInActiveWindow
        } catch (_: Exception) {
            null
        }
        val viewIds = mutableListOf<String>()
        val labels = mutableListOf<String>()

        if (root != null) {
            collectNodeSignals(root, viewIds, labels, depth = 0, maxDepth = 7, budget = IntArray(1) { 90 })
            safeRecycle(root)
        }

        val app = applicationContext as ReelGuardApp
        return app.container.repository.shortVideoDetector.analyze(
            ShortVideoSignalInput(
                packageName = pkg,
                className = className,
                viewIds = viewIds,
                textsAndDescriptions = labels,
                isScrollEvent = isScrollEvent,
                eventTimestampMs = nowMs
            )
        )
    }

    private fun safeRecycle(node: AccessibilityNodeInfo) {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.TIRAMISU) {
            @Suppress("DEPRECATION")
            try {
                node.recycle()
            } catch (_: Exception) {
            }
        }
    }

    private fun collectNodeSignals(
        node: AccessibilityNodeInfo?,
        viewIds: MutableList<String>,
        labels: MutableList<String>,
        depth: Int,
        maxDepth: Int,
        budget: IntArray
    ) {
        if (node == null || depth > maxDepth || budget[0] <= 0) return
        budget[0]--

        node.viewIdResourceName?.takeIf { it.isNotBlank() }?.let { viewIds.add(it) }
        node.contentDescription?.toString()?.takeIf { it.length in 2..60 }?.let { labels.add(it) }
        node.text?.toString()?.takeIf { it.length in 2..40 }?.let { labels.add(it) }

        val childCount = node.childCount
        for (i in 0 until childCount) {
            if (budget[0] <= 0) break
            val child = try {
                node.getChild(i)
            } catch (_: Exception) {
                null
            } ?: continue
            collectNodeSignals(child, viewIds, labels, depth + 1, maxDepth, budget)
            safeRecycle(child)
        }
    }

    private fun handleShortVideoMatch(
        pkg: String,
        detected: Boolean,
        platform: String,
        confidence: DetectionConfidence,
        signal: String,
        nowMs: Long
    ) {
        val app = applicationContext as ReelGuardApp
        val repo = app.container.repository

        if (detected && !inShortVideo) {
            inShortVideo = true
            activeSessionPkg = pkg
            activeSessionStartMs = nowMs
            activeSessionEstVideos = 1
            lastVideoTransitionMs = nowMs
            lastScrollReminderMs = nowMs

            scope.launch {
                val id = repo.startShortVideoSession(pkg, platform, confidence, signal, nowMs)
                activeSessionId = id
                mainHandler.removeCallbacks(tickerRunnable)
                mainHandler.postDelayed(tickerRunnable, 10_000L)
            }
        } else if (!detected && inShortVideo && activeSessionPkg == pkg) {
            closeActiveShortVideoSession(nowMs)
        }
    }

    private fun closeActiveShortVideoSession(nowMs: Long) {
        if (!inShortVideo && activeSessionId <= 0L) return
        mainHandler.removeCallbacks(tickerRunnable)

        val sid = activeSessionId
        val started = activeSessionStartMs
        val est = activeSessionEstVideos
        inShortVideo = false
        activeSessionId = 0L
        activeSessionPkg = ""
        activeSessionStartMs = 0L
        activeSessionEstVideos = 0

        if (sid > 0L && started > 0L) {
            val durationMs = (nowMs - started).coerceAtLeast(0L)
            val app = applicationContext as ReelGuardApp
            scope.launch {
                val repo = app.container.repository
                val finalEst = if (durationMs < 4_000L) {
                    est.coerceAtMost(1)
                } else {
                    maxOf(est, repo.shortVideoDetector.estimateVideosFromDuration(durationMs))
                }
                repo.updateShortVideoSession(sid, nowMs, durationMs, finalEst)
            }
        }
    }

    private suspend fun checkAndEnforceBlocking(
        pkg: String,
        isShortVideoVisible: Boolean,
        nowMs: Long
    ) {
        val app = applicationContext as ReelGuardApp
        val repo = app.container.repository
        val (decision, _) = repo.evaluateBlockingForForeground(
            foregroundPackage = pkg,
            isInShortVideoInterface = isShortVideoVisible,
            nowMs = nowMs
        )

        if (!decision.shouldBlock || decision.triggeredRule == null) return
        // Avoid rapid re-launch loops while BlockingActivity is already transitioning.
        if (nowMs - lastBlockLaunchMs < 1_800L) return
        lastBlockLaunchMs = nowMs

        val rule = decision.triggeredRule
        val usedMin = (rule.usedMs / 60_000L).toInt()
        val appLabel = repo.usageStats.resolveAppLabel(pkg)

        if (decision.useShortVideoBackOnly) {
            // Mode B: exit the Shorts/Reels player cleanly with BACK, then present interruption screen.
            mainHandler.post {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
            repo.recordRestrictionEvent(
                ruleId = rule.ruleId,
                packageName = pkg,
                eventType = RestrictionEventType.TEMP_BACK_BLOCK,
                durationUsedMin = usedMin,
                limitMin = rule.limitMinutes,
                note = "Interrupted ${rule.displayName} (Mode B)"
            )
            launchBlockingScreen(
                ruleId = rule.ruleId,
                ruleName = rule.displayName,
                pkg = pkg,
                appLabel = appLabel,
                usedMs = rule.usedMs,
                limitMinutes = rule.limitMinutes,
                reason = "Short-video limit reached. You can still use normal features of $appLabel."
            )
        } else {
            repo.recordRestrictionEvent(
                ruleId = rule.ruleId,
                packageName = pkg,
                eventType = RestrictionEventType.BLOCK_TRIGGERED,
                durationUsedMin = usedMin,
                limitMin = rule.limitMinutes,
                note = "Blocked $appLabel (${decision.reason})"
            )
            launchBlockingScreen(
                ruleId = rule.ruleId,
                ruleName = rule.displayName,
                pkg = pkg,
                appLabel = appLabel,
                usedMs = rule.usedMs,
                limitMinutes = rule.limitMinutes,
                reason = decision.reason.replace('_', ' ').replaceFirstChar { it.uppercase() }
            )
        }
    }

    private fun launchBlockingScreen(
        ruleId: String,
        ruleName: String,
        pkg: String,
        appLabel: String,
        usedMs: Long,
        limitMinutes: Int,
        reason: String
    ) {
        val intent = Intent(this, BlockingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(BlockingActivity.EXTRA_RULE_ID, ruleId)
            putExtra(BlockingActivity.EXTRA_RULE_NAME, ruleName)
            putExtra(BlockingActivity.EXTRA_PACKAGE_NAME, pkg)
            putExtra(BlockingActivity.EXTRA_APP_LABEL, appLabel)
            putExtra(BlockingActivity.EXTRA_USED_MS, usedMs)
            putExtra(BlockingActivity.EXTRA_LIMIT_MINUTES, limitMinutes)
            putExtra(BlockingActivity.EXTRA_REASON, reason)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            if (PermissionHelper.hasOverlayPermission(this)) {
                overlayBlocker.show(
                    title = "$ruleName Limit Reached",
                    message = "Used ${usedMs / 60_000L}m / ${limitMinutes}m. $reason",
                    onExitHome = {}
                )
            }
        }
    }

    override fun onInterrupt() {
        closeActiveShortVideoSession(System.currentTimeMillis())
        overlayBlocker.dismiss()
    }

    override fun onDestroy() {
        isServiceConnectedFlag = false
        closeActiveShortVideoSession(System.currentTimeMillis())
        overlayBlocker.dismiss()
        mainHandler.removeCallbacksAndMessages(null)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isServiceConnectedFlag: Boolean = false
            private set
    }
}
