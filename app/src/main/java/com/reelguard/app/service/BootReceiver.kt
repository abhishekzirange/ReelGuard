package com.reelguard.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.reelguard.app.ReelGuardApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as ReelGuardApp
                val prefs = app.container.repository.prefs.current()
                DailyReportWorker.schedule(context, prefs.dailySummaryHour, prefs.dailySummaryMinute)
                app.container.repository.syncTodayUsage()
                if (prefs.strictForegroundMonitorEnabled) {
                    MonitorForegroundService.start(context)
                }
            } catch (_: Exception) {
            } finally {
                pending.finish()
            }
        }
    }
}
