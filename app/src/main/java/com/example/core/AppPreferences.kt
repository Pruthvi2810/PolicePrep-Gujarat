package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.academyDataStore: DataStore<Preferences> by preferencesDataStore(name = "gpa_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    GU("gu", "ગુજરાતી"),
    HI("hi", "हिन्दी")
}

data class LocalAccountProfile(
    val hasAccount: Boolean = false,
    val isActive: Boolean = false,
    val pendingCloudSync: Boolean = false,
    val username: String = "",
    val fullName: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val contact: String = "",
    val targetExam: String = "PSI",
    val applyJob: String = "PSI",
    val reservationCategory: String = "GENERAL",
    val district: String = "Gandhinagar",
    val gender: String = "Male",
    val dob: String = "",
    val otpVerified: Boolean = false,
    val otpChannel: String = ""
)

data class UserPrefsState(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val hasCompletedOnboarding: Boolean = false,
    val hasSeenLaunchIntro: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val examAlertsEnabled: Boolean = true,
    val communityAlertsEnabled: Boolean = true,
    val lastSeenNotificationMs: Long = 0L,
    val lastNotifiedBroadcastId: String = "",
    val localAccount: LocalAccountProfile = LocalAccountProfile()
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LAUNCH_INTRO_SEEN = booleanPreferencesKey("launch_intro_seen")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val EXAM_ALERTS = booleanPreferencesKey("exam_alerts")
        val COMMUNITY_ALERTS = booleanPreferencesKey("community_alerts")
        val LAST_SEEN_NOTIFICATION_MS = longPreferencesKey("last_seen_notification_ms")
        val LAST_NOTIFIED_BROADCAST_ID = stringPreferencesKey("last_notified_broadcast_id")

        val LOCAL_HAS_ACCOUNT = booleanPreferencesKey("local_has_account")
        val LOCAL_IS_ACTIVE = booleanPreferencesKey("local_is_active")
        val LOCAL_PENDING_CLOUD_SYNC = booleanPreferencesKey("local_pending_cloud_sync")
        val LOCAL_USERNAME = stringPreferencesKey("local_username")
        val LOCAL_FULL_NAME = stringPreferencesKey("local_full_name")
        val LOCAL_MOBILE = stringPreferencesKey("local_mobile")
        val LOCAL_EMAIL = stringPreferencesKey("local_email")
        val LOCAL_CONTACT = stringPreferencesKey("local_contact")
        val LOCAL_TARGET_EXAM = stringPreferencesKey("local_target_exam")
        val LOCAL_APPLY_JOB = stringPreferencesKey("local_apply_job")
        val LOCAL_CATEGORY = stringPreferencesKey("local_category")
        val LOCAL_DISTRICT = stringPreferencesKey("local_district")
        val LOCAL_GENDER = stringPreferencesKey("local_gender")
        val LOCAL_DOB = stringPreferencesKey("local_dob")
        val LOCAL_OTP_VERIFIED = booleanPreferencesKey("local_otp_verified")
        val LOCAL_OTP_CHANNEL = stringPreferencesKey("local_otp_channel")
    }

    val prefsFlow: Flow<UserPrefsState> = context.academyDataStore.data.map { prefs ->
        val langCode = prefs[Keys.LANGUAGE] ?: "en"
        val themeStr = prefs[Keys.THEME_MODE] ?: "SYSTEM"
        val legacyContact = prefs[Keys.LOCAL_CONTACT] ?: ""
        val mobile = prefs[Keys.LOCAL_MOBILE] ?: legacyContact
        val email = prefs[Keys.LOCAL_EMAIL] ?: ""
        UserPrefsState(
            language = AppLanguage.entries.firstOrNull { it.code == langCode } ?: AppLanguage.EN,
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.SYSTEM,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            hasSeenLaunchIntro = prefs[Keys.LAUNCH_INTRO_SEEN] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            examAlertsEnabled = prefs[Keys.EXAM_ALERTS] ?: true,
            communityAlertsEnabled = prefs[Keys.COMMUNITY_ALERTS] ?: true,
            lastSeenNotificationMs = prefs[Keys.LAST_SEEN_NOTIFICATION_MS] ?: 0L,
            lastNotifiedBroadcastId = prefs[Keys.LAST_NOTIFIED_BROADCAST_ID] ?: "",
            localAccount = LocalAccountProfile(
                hasAccount = prefs[Keys.LOCAL_HAS_ACCOUNT] ?: false,
                isActive = prefs[Keys.LOCAL_IS_ACTIVE] ?: false,
                pendingCloudSync = prefs[Keys.LOCAL_PENDING_CLOUD_SYNC] ?: false,
                username = prefs[Keys.LOCAL_USERNAME] ?: "",
                fullName = prefs[Keys.LOCAL_FULL_NAME] ?: "",
                mobileNumber = mobile,
                email = email,
                contact = legacyContact.ifBlank { mobile },
                targetExam = prefs[Keys.LOCAL_TARGET_EXAM] ?: "PSI",
                applyJob = prefs[Keys.LOCAL_APPLY_JOB] ?: "PSI",
                reservationCategory = prefs[Keys.LOCAL_CATEGORY] ?: "GENERAL",
                district = prefs[Keys.LOCAL_DISTRICT] ?: "Gandhinagar",
                gender = prefs[Keys.LOCAL_GENDER] ?: "Male",
                dob = prefs[Keys.LOCAL_DOB] ?: "",
                otpVerified = prefs[Keys.LOCAL_OTP_VERIFIED] ?: false,
                otpChannel = prefs[Keys.LOCAL_OTP_CHANNEL] ?: ""
            )
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.academyDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.academyDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.academyDataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun setLaunchIntroSeen(seen: Boolean) {
        context.academyDataStore.edit { it[Keys.LAUNCH_INTRO_SEEN] = seen }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.academyDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setExamAlerts(enabled: Boolean) {
        context.academyDataStore.edit { it[Keys.EXAM_ALERTS] = enabled }
    }

    suspend fun setCommunityAlerts(enabled: Boolean) {
        context.academyDataStore.edit { it[Keys.COMMUNITY_ALERTS] = enabled }
    }

    suspend fun markNotificationsSeen(timestampMs: Long) {
        context.academyDataStore.edit { prefs ->
            val current = prefs[Keys.LAST_SEEN_NOTIFICATION_MS] ?: 0L
            if (timestampMs > current) {
                prefs[Keys.LAST_SEEN_NOTIFICATION_MS] = timestampMs
            }
        }
    }

    suspend fun markBroadcastDelivered(notificationId: String) {
        context.academyDataStore.edit { it[Keys.LAST_NOTIFIED_BROADCAST_ID] = notificationId }
    }

    suspend fun saveLocalAccount(account: LocalAccountProfile) {
        context.academyDataStore.edit { prefs ->
            prefs[Keys.LOCAL_HAS_ACCOUNT] = account.hasAccount
            prefs[Keys.LOCAL_IS_ACTIVE] = account.isActive
            prefs[Keys.LOCAL_PENDING_CLOUD_SYNC] = account.pendingCloudSync
            prefs[Keys.LOCAL_USERNAME] = account.username.trim().take(30)
            prefs[Keys.LOCAL_FULL_NAME] = account.fullName.trim().take(80)
            prefs[Keys.LOCAL_MOBILE] = account.mobileNumber.trim().take(20)
            prefs[Keys.LOCAL_EMAIL] = account.email.trim().take(120)
            prefs[Keys.LOCAL_CONTACT] = account.mobileNumber.ifBlank { account.contact }.trim().take(120)
            prefs[Keys.LOCAL_TARGET_EXAM] = account.targetExam
            prefs[Keys.LOCAL_APPLY_JOB] = account.applyJob
            prefs[Keys.LOCAL_CATEGORY] = account.reservationCategory
            prefs[Keys.LOCAL_DISTRICT] = account.district
            prefs[Keys.LOCAL_GENDER] = account.gender
            prefs[Keys.LOCAL_DOB] = account.dob.trim().take(20)
            prefs[Keys.LOCAL_OTP_VERIFIED] = account.otpVerified
            prefs[Keys.LOCAL_OTP_CHANNEL] = account.otpChannel.trim().take(20)
        }
    }

    suspend fun markCloudSyncCompleted() {
        context.academyDataStore.edit { prefs ->
            prefs[Keys.LOCAL_PENDING_CLOUD_SYNC] = false
            prefs[Keys.LOCAL_IS_ACTIVE] = false
        }
    }

    suspend fun setLocalAccountActive(active: Boolean) {
        context.academyDataStore.edit { prefs ->
            prefs[Keys.LOCAL_IS_ACTIVE] = active
        }
    }

    suspend fun clearLocalAccount() {
        context.academyDataStore.edit { prefs ->
            prefs[Keys.LOCAL_HAS_ACCOUNT] = false
            prefs[Keys.LOCAL_IS_ACTIVE] = false
            prefs[Keys.LOCAL_PENDING_CLOUD_SYNC] = false
            prefs.remove(Keys.LOCAL_USERNAME)
            prefs.remove(Keys.LOCAL_FULL_NAME)
            prefs.remove(Keys.LOCAL_MOBILE)
            prefs.remove(Keys.LOCAL_EMAIL)
            prefs.remove(Keys.LOCAL_CONTACT)
            prefs.remove(Keys.LOCAL_TARGET_EXAM)
            prefs.remove(Keys.LOCAL_APPLY_JOB)
            prefs.remove(Keys.LOCAL_CATEGORY)
            prefs.remove(Keys.LOCAL_DISTRICT)
            prefs.remove(Keys.LOCAL_GENDER)
            prefs.remove(Keys.LOCAL_DOB)
            prefs.remove(Keys.LOCAL_OTP_VERIFIED)
            prefs.remove(Keys.LOCAL_OTP_CHANNEL)
        }
    }
}
