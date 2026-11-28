package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object AcademyNotificationHelper {
    const val CHANNEL_EXAM_RESULTS = "academy_exam_results"
    const val CHANNEL_MOCK_TESTS = "academy_mock_tests"
    const val CHANNEL_SUBSCRIPTIONS = "academy_subscriptions"
    const val CHANNEL_ANNOUNCEMENTS = "academy_announcements"

    const val TYPE_EXAM_RESULT = "exam_result"
    const val TYPE_MOCK_TEST = "mock_test"
    const val TYPE_SUBSCRIPTION_STATUS = "subscription_status"
    const val TYPE_ADMIN_BROADCAST = "admin_broadcast"

    const val EXTRA_NOTIFICATION_ROUTE = "extra_notification_route"
    const val EXTRA_NOTIFICATION_TYPE = "extra_notification_type"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Academy Announcements",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Important broadcasts, exam schedule updates, and notices from Academy Admins."
            },
            NotificationChannel(
                CHANNEL_EXAM_RESULTS,
                "Exam Results & Scorecards",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Alerts when your mock test evaluation and scorecard are ready."
            },
            NotificationChannel(
                CHANNEL_MOCK_TESTS,
                "Upcoming & New Mock Tests",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Alerts for newly published PSI, LRD, and Jail Sepoy mock tests."
            },
            NotificationChannel(
                CHANNEL_SUBSCRIPTIONS,
                "Subscription Status Updates",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Confirmations for plan upgrades and subscription renewals."
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun channelForType(type: String): String = when (type) {
        TYPE_EXAM_RESULT -> CHANNEL_EXAM_RESULTS
        TYPE_SUBSCRIPTION_STATUS -> CHANNEL_SUBSCRIPTIONS
        TYPE_ADMIN_BROADCAST -> CHANNEL_ANNOUNCEMENTS
        else -> CHANNEL_MOCK_TESTS
    }

    fun defaultRouteForType(type: String): String = when (type) {
        TYPE_EXAM_RESULT -> "tests"
        TYPE_SUBSCRIPTION_STATUS -> "subscription"
        TYPE_ADMIN_BROADCAST -> "notifications"
        else -> "tests"
    }

    fun showNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        route: String? = null
    ) {
        if (!hasNotificationPermission(context)) return
        ensureNotificationChannels(context)

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channelId = channelForType(type)
        val targetRoute = route?.takeIf { it.isNotBlank() } ?: defaultRouteForType(type)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIFICATION_ROUTE, targetRoute)
            putExtra(EXTRA_NOTIFICATION_TYPE, type)
        }
        val requestCode = (type.hashCode() and 0x7FFF) + ((System.currentTimeMillis() and 0xFF).toInt())
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_academy)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (channelId == CHANNEL_MOCK_TESTS) NotificationCompat.PRIORITY_DEFAULT
                else NotificationCompat.PRIORITY_HIGH
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        val notificationId = ((System.currentTimeMillis() xor type.hashCode().toLong()) and 0x7FFFFFFFL).toInt()
        manager.notify(notificationId, notification)
    }
}
