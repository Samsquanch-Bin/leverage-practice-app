package com.samsquanch.leveragepractice

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.concurrent.atomic.AtomicInteger

object Notifs {
    private const val ONGOING = "running"
    private const val EVENTS = "trade_alerts"
    const val ONGOING_ID = 1
    private val nextId = AtomicInteger(100)

    fun channels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(ONGOING, "Running in background", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shown while your trades or the bot are being watched"
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(EVENTS, "Trade alerts", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Stop losses, take profits, liquidations, filled orders and bot results"
            }
        )
    }

    private fun openApp(c: Context): PendingIntent {
        val i = Intent(c, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun ongoing(c: Context, text: String): Notification =
        NotificationCompat.Builder(c, ONGOING)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle("Leverage Practice")
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openApp(c))
            .build()

    fun canPost(c: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun updateOngoing(c: Context, text: String) {
        if (!canPost(c)) return
        try {
            NotificationManagerCompat.from(c).notify(ONGOING_ID, ongoing(c, text))
        } catch (_: SecurityException) {
        }
    }

    fun event(c: Context, title: String, text: String) {
        if (!canPost(c)) return
        val n = NotificationCompat.Builder(c, EVENTS)
            .setSmallIcon(R.drawable.ic_stat)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openApp(c))
            .build()
        try {
            NotificationManagerCompat.from(c).notify(nextId.getAndIncrement(), n)
        } catch (_: SecurityException) {
        }
    }
}
