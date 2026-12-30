package com.reelguard.app.data.usage

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.reelguard.app.core.tracking.TrackedApps

data class AppUsageRecord(
    val packageName: String,
    val appLabel: String,
    val foregroundMs: Long,
    val openCount: Int
)

/**
 * Reads real foreground app usage and app open counts from Android's UsageStatsManager.
 * Uses queryEvents (ACTIVITY_RESUMED / ACTIVITY_PAUSED) over the exact logical day window
 * for higher accuracy across custom reset hours (e.g. 04:00 AM).
 */
class UsageStatsRepository(private val context: Context) {

    private val usageStatsManager: UsageStatsManager?
        get() = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager

    private val labelCache = mutableMapOf<String, String>()

    fun queryWindowUsage(startEpochMs: Long, endEpochMs: Long): List<AppUsageRecord> {
        if (!PermissionHelper.hasUsageStatsPermission(context)) return emptyList()
        val mgr = usageStatsManager ?: return emptyList()
        if (endEpochMs <= startEpochMs) return emptyList()

        val launchers = PermissionHelper.getHomeLauncherPackages(context)
        val activeStartByPkg = mutableMapOf<String, Long>()
        val durationByPkg = mutableMapOf<String, Long>()
        val opensByPkg = mutableMapOf<String, Int>()

        try {
            val events = mgr.queryEvents(startEpochMs, endEpochMs)
            val event = UsageEvents.Event()
            var lastEventPkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == "android" || pkg == "com.android.systemui" || pkg in launchers) {
                    // Switching to home/system UI closes any open app session.
                    if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                        activeStartByPkg.forEach { (openPkg, openedAt) ->
                            val delta = (event.timeStamp - openedAt).coerceIn(0L, 6 * 3_600_000L)
                            if (delta > 0L) durationByPkg[openPkg] = (durationByPkg[openPkg] ?: 0L) + delta
                        }
                        activeStartByPkg.clear()
                        lastEventPkg = pkg
                    }
                    continue
                }

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (!activeStartByPkg.containsKey(pkg)) {
                            activeStartByPkg[pkg] = event.timeStamp
                        }
                        if (lastEventPkg != pkg) {
                            opensByPkg[pkg] = (opensByPkg[pkg] ?: 0) + 1
                            lastEventPkg = pkg
                        }
                    }

                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED,
                    @Suppress("DEPRECATION")
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        val started = activeStartByPkg.remove(pkg)
                        if (started != null) {
                            val delta = (event.timeStamp - started).coerceIn(0L, 6 * 3_600_000L)
                            if (delta > 0L) {
                                durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + delta
                            }
                        }
                    }
                }
            }

            // Close any session still open at query end (capped at 4 hours to avoid screen-off inflation).
            activeStartByPkg.forEach { (pkg, openedAt) ->
                val delta = (endEpochMs - openedAt).coerceIn(0L, 4 * 3_600_000L)
                if (delta > 0L) {
                    durationByPkg[pkg] = (durationByPkg[pkg] ?: 0L) + delta
                }
            }
        } catch (_: SecurityException) {
            return emptyList()
        }

        // Fallback to queryUsageStats if queryEvents returned nothing (some OEM ROMs trim old events).
        if (durationByPkg.isEmpty()) {
            try {
                val stats = mgr.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startEpochMs, endEpochMs)
                stats?.forEach { us ->
                    val pkg = us.packageName ?: return@forEach
                    if (pkg == "android" || pkg == "com.android.systemui" || pkg in launchers) return@forEach
                    val fg = us.totalTimeInForeground
                    if (fg > 0L) {
                        durationByPkg[pkg] = maxOf(durationByPkg[pkg] ?: 0L, fg)
                    }
                }
            } catch (_: SecurityException) {
                return emptyList()
            }
        }

        return durationByPkg
            .filter { (pkg, ms) -> ms >= 1_000L && pkg != context.packageName }
            .map { (pkg, ms) ->
                AppUsageRecord(
                    packageName = pkg,
                    appLabel = resolveAppLabel(pkg),
                    foregroundMs = ms,
                    openCount = opensByPkg[pkg] ?: 1
                )
            }
            .sortedByDescending { it.foregroundMs }
    }

    fun resolveAppLabel(packageName: String): String {
        labelCache[packageName]?.let { return it }
        TrackedApps.DEFAULT_SOCIAL_PACKAGES[packageName]?.let {
            labelCache[packageName] = it
            return it
        }
        val label = try {
            val pm = context.packageManager
            val info = pm.getApplicationInfo(packageName, 0)
            pm.getApplicationLabel(info).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName.substringAfterLast('.').replaceFirstChar { it.uppercase() }
        }
        labelCache[packageName] = label
        return label
    }

    fun listInstalledLaunchableApps(): List<Pair<String, String>> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val launchers = PermissionHelper.getHomeLauncherPackages(context)
        return context.packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || pkg in launchers) return@mapNotNull null
                if (TrackedApps.isExemptPackage(pkg, launchers)) return@mapNotNull null
                val label = ri.loadLabel(context.packageManager).toString()
                pkg to label
            }
            .distinctBy { it.first }
            .sortedBy { it.second.lowercase() }
    }
}
