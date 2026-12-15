package com.example.myapplication.notifications

import android.Manifest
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
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import java.util.concurrent.TimeUnit

class HourlyReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        if (!canPostNotifications(applicationContext)) {
            return Result.success()
        }

        ensureChannel(applicationContext)

        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val index = prefs.getInt(KEY_PROMPT_INDEX, 0).coerceAtLeast(0) % PROMPTS.size
        val prompt = PROMPTS[index]
        prefs.edit().putInt(KEY_PROMPT_INDEX, (index + 1) % PROMPTS.size).apply()

        val tapIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(prompt.first)
            .setContentText(prompt.second)
            .setStyle(NotificationCompat.BigTextStyle().bigText(prompt.second))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission revoked at runtime; fail gracefully without crashing.
        }

        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "truthlens_hourly_tips"
        const val CHANNEL_NAME = "TruthLens Fact-Check Reminders"
        private const val UNIQUE_WORK_NAME = "truthlens_hourly_verification_reminder"
        private const val PREFS_NAME = "truthlens_hourly_reminder_prefs"
        private const val KEY_PROMPT_INDEX = "prompt_index"
        private const val NOTIFICATION_ID = 4102

        private val PROMPTS = listOf(
            "Verify Before You Share" to "Spot a viral forward? Verify claims, links & AI images in seconds with TruthLens.",
            "Scan Suspicious Headlines" to "Before you share, scan suspicious headlines and screenshots with TruthLens.",
            "Check Image Authenticity" to "Check if an image is AI-generated or authentic using TruthLens Forensics.",
            "Cross-Check Breaking News" to "Verify breaking news URLs against credible reporting with TruthLens.",
            "Stay Sharp Against Misinformation" to "Got a questionable screenshot or quote? Run a quick TruthLens check anytime."
        )

        fun schedule(context: Context) {
            val appContext = context.applicationContext
            ensureChannel(appContext)
            val request = PeriodicWorkRequestBuilder<HourlyReminderWorker>(1, TimeUnit.HOURS)
                .build()
            WorkManager.getInstance(appContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                    ?: return
                if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                    val channel = NotificationChannel(
                        CHANNEL_ID,
                        CHANNEL_NAME,
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Hourly media-literacy and fact-checking reminders from TruthLens"
                    }
                    manager.createNotificationChannel(channel)
                }
            }
        }

        private fun canPostNotifications(context: Context): Boolean {
            if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }
    }
}
