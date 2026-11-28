package com.example.notifications

import android.util.Log
import com.example.core.AppPreferences
import com.example.data.AcademyRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

private const val FCM_TAG = "AcademyMessagingSvc"

class AcademyMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        AcademyNotificationHelper.ensureNotificationChannels(applicationContext)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(FCM_TAG, "Refreshed FCM registration token received.")
        if (Firebase.auth.currentUser == null) return
        serviceScope.launch {
            runCatching {
                val prefs = AppPreferences(applicationContext).prefsFlow.first()
                AcademyRepository(applicationContext).registerFcmToken(
                    token = token,
                    notificationsEnabled = prefs.notificationsEnabled,
                    examAlertsEnabled = prefs.examAlertsEnabled
                )
            }.onFailure { err ->
                Log.w(FCM_TAG, "Failed to sync refreshed FCM token: ${err.message}")
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val prefs = runCatching {
            runBlocking { AppPreferences(applicationContext).prefsFlow.first() }
        }.getOrNull()

        if (prefs != null && !prefs.notificationsEnabled) {
            Log.d(FCM_TAG, "Notification suppressed because user disabled Academy alerts.")
            return
        }

        val data = message.data
        val type = data["type"].orEmpty().ifBlank { AcademyNotificationHelper.TYPE_MOCK_TEST }
        if (prefs != null && type == AcademyNotificationHelper.TYPE_MOCK_TEST && !prefs.examAlertsEnabled) {
            Log.d(FCM_TAG, "Mock test alert suppressed by user preference.")
            return
        }

        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.title?.takeIf { it.isNotBlank() }
            ?: defaultTitleForType(type)
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: message.notification?.body?.takeIf { it.isNotBlank() }
            ?: return
        val route = data["route"]

        AcademyNotificationHelper.showNotification(
            context = applicationContext,
            type = type,
            title = title,
            body = body,
            route = route
        )
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun defaultTitleForType(type: String): String = when (type) {
        AcademyNotificationHelper.TYPE_EXAM_RESULT -> "New Exam Result Ready"
        AcademyNotificationHelper.TYPE_SUBSCRIPTION_STATUS -> "Subscription Status Updated"
        AcademyNotificationHelper.TYPE_ADMIN_BROADCAST -> "Academy Announcement"
        else -> "Upcoming Mock Test Alert"
    }
}
