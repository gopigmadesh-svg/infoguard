package com.example.myapplication.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.network.repository.SessionManager
import com.google.firebase.messaging.FirebaseMessaging
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class AppNotificationRecord(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val timestampMillis: Long,
    val isUnread: Boolean
)

class TruthLensReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sessionManager = SessionManager(context.applicationContext)
        if (!sessionManager.isLoggedIn || !sessionManager.pushNotificationsEnabled) return

        when (intent.action) {
            TruthLensNotificationHelper.ACTION_DAILY_REMINDER -> {
                TruthLensNotificationHelper.notifyReminder(
                    context = context.applicationContext,
                    sessionManager = sessionManager,
                    title = "Verify Before Sharing",
                    message = "Take a moment to scan trending headlines with TruthLens before sharing.",
                    isWeeklySummary = false
                )
            }
            TruthLensNotificationHelper.ACTION_WEEKLY_SUMMARY -> {
                TruthLensNotificationHelper.notifyReminder(
                    context = context.applicationContext,
                    sessionManager = sessionManager,
                    title = "TruthLens Weekly Summary",
                    message = "Open History & TrendScore to review your fact-check accuracy over the past 7 days.",
                    isWeeklySummary = true
                )
            }
        }
    }
}

object TruthLensNotificationHelper {
    const val CHANNEL_GENERAL = "truthlens_general"
    const val CHANNEL_REMINDERS = "truthlens_reminders"
    const val CHANNEL_WEEKLY = "truthlens_weekly"
    const val CHANNEL_SECURITY = "truthlens_security"

    const val ACTION_DAILY_REMINDER = "com.example.myapplication.ACTION_DAILY_REMINDER"
    const val ACTION_WEEKLY_SUMMARY = "com.example.myapplication.ACTION_WEEKLY_SUMMARY"

    private const val MAX_FEED_ITEMS = 30
    private const val DAILY_REQUEST_CODE = 4101
    private const val WEEKLY_REQUEST_CODE = 4102

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_GENERAL,
                "Fact-Check Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when news, image, or URL scans finish."
            },
            NotificationChannel(
                CHANNEL_REMINDERS,
                "Fact-Check Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Scheduled verification and source-check reminders."
            },
            NotificationChannel(
                CHANNEL_WEEKLY,
                "Weekly Summary",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Weekly digest of your checked claims and TrendScore."
            },
            NotificationChannel(
                CHANNEL_SECURITY,
                "Security & Login Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Sign-in notifications when your TruthLens account logs in."
            }
        )
        channels.forEach { manager.createNotificationChannel(it) }
    }

    fun hasRuntimeNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canPostSystemNotifications(context: Context): Boolean {
        if (!hasRuntimeNotificationPermission(context)) return false
        return try {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        } catch (_: SecurityException) {
            false
        }
    }

    fun isWithinQuietHours(hourOfDay: Int, quietHoursEnabled: Boolean): Boolean {
        if (!quietHoursEnabled) return false
        return hourOfDay >= 22 || hourOfDay < 7
    }

    fun buildLoginSignature(email: String, token: String?): String {
        val normEmail = email.trim().lowercase()
        val tokenTail = token?.trim()?.takeLast(16).orEmpty()
        return "$normEmail|$tokenTail"
    }

    fun notifyLoginAlert(
        context: Context,
        sessionManager: SessionManager,
        email: String,
        token: String?
    ): Boolean {
        if (!sessionManager.loginAlertsEnabled) return false
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty()) return false

        val signature = buildLoginSignature(cleanEmail, token)
        if (signature.isNotBlank() && signature == sessionManager.lastLoginAlertSignature) {
            return false
        }
        sessionManager.lastLoginAlertSignature = signature

        val deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        val title = "Security Login Alert"
        val body = "Signed in as $cleanEmail on $deviceName."

        appendNotificationRecord(
            sessionManager = sessionManager,
            title = title,
            subtitle = body,
            category = "security"
        )

        postSystemNotification(
            context = context,
            channelId = CHANNEL_SECURITY,
            notificationId = (System.currentTimeMillis() % 100000).toInt() + 2000,
            title = title,
            message = body,
            priority = NotificationCompat.PRIORITY_HIGH
        )
        return true
    }

    fun syncMisinformationAlertsTopic(enabled: Boolean) {
        runCatching {
            if (enabled) {
                FirebaseMessaging.getInstance().subscribeToTopic("misinformation_alerts")
            } else {
                FirebaseMessaging.getInstance().unsubscribeFromTopic("misinformation_alerts")
            }
        }
    }

    fun notifyScanComplete(
        context: Context,
        sessionManager: SessionManager,
        claimTitle: String,
        verdict: String,
        trustScore: Int?
    ): Boolean {
        if (!sessionManager.pushNotificationsEnabled) return false
        val shortTitle = claimTitle.trim().take(72).ifEmpty { "Claim Analysis" }
        val scorePart = trustScore?.let { "$it%" } ?: "N/A"

        val isHighRisk = (trustScore != null && trustScore < 40) ||
            verdict.contains("False", ignoreCase = true) ||
            verdict.contains("Fake", ignoreCase = true) ||
            verdict.contains("Manipulated", ignoreCase = true) ||
            verdict.contains("High Risk", ignoreCase = true) ||
            verdict.contains("Critical", ignoreCase = true)

        if (isHighRisk) {
            val alertTitle = "Misinformation Alert"
            val alertBody = "High misinformation risk detected in your scan ($scorePart). Tap to review the evidence."

            appendNotificationRecord(
                sessionManager = sessionManager,
                title = alertTitle,
                subtitle = alertBody,
                category = "scan"
            )

            postSystemNotification(
                context = context,
                channelId = CHANNEL_GENERAL,
                notificationId = (System.currentTimeMillis() % 100000).toInt() + 1000,
                title = alertTitle,
                message = alertBody,
                priority = NotificationCompat.PRIORITY_HIGH
            )
            return true
        }

        val title = "Fact-Check Complete"
        val body = "$shortTitle • $verdict ($scorePart)"

        appendNotificationRecord(
            sessionManager = sessionManager,
            title = title,
            subtitle = body,
            category = "scan"
        )

        postSystemNotification(
            context = context,
            channelId = CHANNEL_GENERAL,
            notificationId = (System.currentTimeMillis() % 100000).toInt() + 1000,
            title = title,
            message = body
        )
        return true
    }

    fun notifyReminder(
        context: Context,
        sessionManager: SessionManager,
        title: String,
        message: String,
        isWeeklySummary: Boolean = false
    ): Boolean {
        if (!sessionManager.pushNotificationsEnabled) return false
        if (isWeeklySummary && !sessionManager.weeklySummaryEnabled) return false
        if (!isWeeklySummary && !sessionManager.factCheckRemindersEnabled) return false

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (isWithinQuietHours(currentHour, sessionManager.quietHoursEnabled)) {
            return false
        }

        appendNotificationRecord(
            sessionManager = sessionManager,
            title = title,
            subtitle = message,
            category = if (isWeeklySummary) "summary" else "reminder"
        )

        postSystemNotification(
            context = context,
            channelId = if (isWeeklySummary) CHANNEL_WEEKLY else CHANNEL_REMINDERS,
            notificationId = if (isWeeklySummary) WEEKLY_REQUEST_CODE else DAILY_REQUEST_CODE,
            title = title,
            message = message
        )
        return true
    }

    fun syncReminderSchedules(context: Context, sessionManager: SessionManager) {
        ensureChannels(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        val dailyIntent = PendingIntent.getBroadcast(
            context,
            DAILY_REQUEST_CODE,
            Intent(context, TruthLensReminderReceiver::class.java).apply { action = ACTION_DAILY_REMINDER },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val weeklyIntent = PendingIntent.getBroadcast(
            context,
            WEEKLY_REQUEST_CODE,
            Intent(context, TruthLensReminderReceiver::class.java).apply { action = ACTION_WEEKLY_SUMMARY },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (sessionManager.pushNotificationsEnabled && sessionManager.factCheckRemindersEnabled) {
            val triggerAt = System.currentTimeMillis() + AlarmManager.INTERVAL_DAY
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                AlarmManager.INTERVAL_DAY,
                dailyIntent
            )
        } else {
            alarmManager.cancel(dailyIntent)
        }

        if (sessionManager.pushNotificationsEnabled && sessionManager.weeklySummaryEnabled) {
            val weekInterval = AlarmManager.INTERVAL_DAY * 7L
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + weekInterval,
                weekInterval,
                weeklyIntent
            )
        } else {
            alarmManager.cancel(weeklyIntent)
        }
    }

    private fun postSystemNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        message: String,
        priority: Int = NotificationCompat.PRIORITY_HIGH
    ) {
        if (!canPostSystemNotifications(context)) return
        ensureChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setAutoCancel(true)
            .setPriority(priority)
            .setContentIntent(contentPendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun loadNotificationFeed(sessionManager: SessionManager): List<AppNotificationRecord> {
        val raw = sessionManager.notificationsLogJson
        if (raw.isBlank() || raw == "[]") return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title", "")
                    if (title.isBlank()) continue
                    add(
                        AppNotificationRecord(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            title = title,
                            subtitle = obj.optString("subtitle", ""),
                            category = obj.optString("category", "scan"),
                            timestampMillis = obj.optLong("timestampMillis", System.currentTimeMillis()),
                            isUnread = obj.optBoolean("isUnread", true)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveNotificationFeed(sessionManager: SessionManager, records: List<AppNotificationRecord>) {
        val arr = JSONArray()
        records.take(MAX_FEED_ITEMS).forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("title", rec.title)
                    put("subtitle", rec.subtitle)
                    put("category", rec.category)
                    put("timestampMillis", rec.timestampMillis)
                    put("isUnread", rec.isUnread)
                }
            )
        }
        sessionManager.notificationsLogJson = arr.toString()
    }

    fun appendNotificationRecord(
        sessionManager: SessionManager,
        title: String,
        subtitle: String,
        category: String
    ): AppNotificationRecord {
        val record = AppNotificationRecord(
            id = UUID.randomUUID().toString(),
            title = title,
            subtitle = subtitle,
            category = category,
            timestampMillis = System.currentTimeMillis(),
            isUnread = true
        )
        val updated = listOf(record) + loadNotificationFeed(sessionManager)
        saveNotificationFeed(sessionManager, updated)
        return record
    }

    fun markNotificationRead(sessionManager: SessionManager, id: String): List<AppNotificationRecord> {
        val updated = loadNotificationFeed(sessionManager).map {
            if (it.id == id) it.copy(isUnread = false) else it
        }
        saveNotificationFeed(sessionManager, updated)
        return updated
    }

    fun markAllNotificationsRead(sessionManager: SessionManager): List<AppNotificationRecord> {
        val updated = loadNotificationFeed(sessionManager).map { it.copy(isUnread = false) }
        saveNotificationFeed(sessionManager, updated)
        return updated
    }

    fun formatRelativeTime(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val diffSec = ((nowMillis - timestampMillis) / 1000L).coerceAtLeast(0L)
        return when {
            diffSec < 60L -> "Just now"
            diffSec < 3600L -> "${diffSec / 60L} min ago"
            diffSec < 86400L -> {
                val h = diffSec / 3600L
                if (h == 1L) "1 hour ago" else "$h hours ago"
            }
            diffSec < 172800L -> "Yesterday"
            else -> "${diffSec / 86400L} days ago"
        }
    }
}
