package com.reelguard.app.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.reelguard.app.MainActivity
import com.reelguard.app.R
import com.reelguard.app.data.usage.PermissionHelper

object NotificationHelper {
    const val CHANNEL_ALERTS = "reelguard_alerts"
    const val CHANNEL_REMINDERS = "reelguard_reminders"
    const val CHANNEL_SUMMARY = "reelguard_summary"
    const val CHANNEL_MONITOR = "reelguard_monitor"

    const val MONITOR_NOTIFICATION_ID = 4100
    private const val SUMMARY_NOTIFICATION_ID = 4200
    private const val SCROLL_REMINDER_ID = 4300

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Usage Alerts & Limits",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notifies when you reach warning thresholds or a daily usage limit."
        }

        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Scrolling Break Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle reminders after continuous short-video scrolling."
        }

        val summary = NotificationChannel(
            CHANNEL_SUMMARY,
            "Daily Discipline Reports",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening screen time summary and streak report."
        }

        val monitor = NotificationChannel(
            CHANNEL_MONITOR,
            "Background Protection Monitor",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Persistent indicator while the optional foreground monitor is enabled."
            setShowBadge(false)
        }

        nm.createNotificationChannels(listOf(alerts, reminders, summary, monitor))
    }

    private fun mainPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showWarning(context: Context, ruleId: String, title: String, body: String) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_stat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainPendingIntent(context))
            .setAutoCancel(true)
            .build()
        safeNotify(context, 1000 + (ruleId.hashCode() and 0x0FFF), notif)
    }

    fun showLimitReached(context: Context, ruleId: String, title: String, body: String) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val notif = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_shield_stat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(mainPendingIntent(context))
            .setAutoCancel(true)
            .build()
        safeNotify(context, 2000 + (ruleId.hashCode() and 0x0FFF), notif)
    }

    fun showScrollReminder(context: Context, platform: String, minutesInSession: Int) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val body = "You've been watching $platform for about ${minutesInSession}m continuously. Consider taking a quick breath or stepping away."
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_shield_stat)
            .setContentTitle("Scroll check-in · $platform")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainPendingIntent(context))
            .setAutoCancel(true)
            .build()
        safeNotify(context, SCROLL_REMINDER_ID, notif)
    }

    fun showDailySummary(context: Context, title: String, body: String) {
        if (!PermissionHelper.hasNotificationPermission(context)) return
        val notif = NotificationCompat.Builder(context, CHANNEL_SUMMARY)
            .setSmallIcon(R.drawable.ic_shield_stat)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(mainPendingIntent(context))
            .setAutoCancel(true)
            .build()
        safeNotify(context, SUMMARY_NOTIFICATION_ID, notif)
    }

    fun buildMonitorNotification(context: Context, statusText: String) =
        NotificationCompat.Builder(context, CHANNEL_MONITOR)
            .setSmallIcon(R.drawable.ic_shield_stat)
            .setContentTitle("ReelGuard Protection Active")
            .setContentText(statusText)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(mainPendingIntent(context))
            .build()

    private fun safeNotify(context: Context, id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify.
        }
    }
}
