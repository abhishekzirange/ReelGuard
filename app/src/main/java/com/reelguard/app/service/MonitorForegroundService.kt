package com.reelguard.app.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.reelguard.app.ReelGuardApp
import com.reelguard.app.data.usage.PermissionHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * OPTIONAL lightweight foreground service. Started ONLY when the user explicitly toggles
 * "Strict Foreground Monitor" in Settings and grants required permissions.
 * Uses a calm 60-second usage sync cadence rather than aggressive polling to protect battery life.
 */
class MonitorForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = NotificationHelper.buildMonitorNotification(
            this,
            "Monitoring your daily screen time limits offline"
        )
        startForeground(NotificationHelper.MONITOR_NOTIFICATION_ID, notification)

        if (monitorJob?.isActive != true) {
            monitorJob = scope.launch {
                val repo = (applicationContext as ReelGuardApp).container.repository
                while (isActive) {
                    if (!PermissionHelper.hasUsageStatsPermission(this@MonitorForegroundService)) {
                        delay(60_000L)
                        continue
                    }
                    try {
                        val state = repo.syncTodayUsage()
                        val summary = "Today: ${repo.dateCalc.formatDurationShort(state.totalScreenMs)} · " +
                            "Shorts/Reels: ${repo.dateCalc.formatDurationShort(state.totalShortsReelsMs)}"
                        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                        nm.notify(
                            NotificationHelper.MONITOR_NOTIFICATION_ID,
                            NotificationHelper.buildMonitorNotification(this@MonitorForegroundService, summary)
                        )
                    } catch (_: Exception) {
                    }
                    delay(60_000L)
                }
            }
        }
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.reelguard.app.STOP_MONITOR"

        fun start(context: Context) {
            if (!PermissionHelper.hasUsageStatsPermission(context)) return
            val intent = Intent(context, MonitorForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MonitorForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
