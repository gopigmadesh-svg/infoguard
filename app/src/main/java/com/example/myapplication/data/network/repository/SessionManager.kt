package com.example.myapplication.data.network.repository

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.myapplication.data.network.client.NetworkConfig
import com.example.myapplication.data.network.client.RetrofitClient
import com.example.myapplication.data.network.model.UserDto
import com.example.myapplication.data.network.model.UserProfileDto
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Manages local user session and credentials storage using Android SharedPreferences.
 */
class SessionManager(context: Context) {

    private val appContext: Context = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        if (NetworkConfig.currentAuthToken.isNullOrEmpty()) {
            val savedToken = authToken
            if (!savedToken.isNullOrEmpty()) {
                NetworkConfig.currentAuthToken = savedToken
            }
        }
        if (NetworkConfig.savedCustomBaseUrl == null) {
            val savedBaseUrl = NetworkConfig.loadSavedBaseUrl(appContext)
            if (!savedBaseUrl.isNullOrBlank() && NetworkConfig.currentBaseUrl != savedBaseUrl) {
                RetrofitClient.updateBaseUrl(savedBaseUrl)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "truthlens_user_session"
        private const val KEY_DEVICE_RECOVERY_PREFIX = "device_recovery_"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEYSTORE_ALIAS = "truthlens_auth_token_key"
        private const val ENC_PREFIX = "enc_v1:"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_USER_BIO = "user_bio"
        private const val KEY_USER_AVATAR = "user_avatar"
        private const val KEY_AUTH_TOKEN = "auth_token"
        private const val KEY_APP_THEME = "app_theme"
        private const val KEY_PUSH_NOTIFICATIONS = "push_notifications"
        private const val KEY_FACT_CHECK_REMINDERS = "fact_check_reminders"
        private const val KEY_WEEKLY_SUMMARY = "weekly_summary"
        private const val KEY_PREFERRED_LANGUAGE = "preferred_language"
        private const val KEY_TEXT_SCALE = "text_scale"
        private const val KEY_BIOMETRIC_LOCK = "biometric_lock"
        private const val KEY_BIOMETRIC_LOCK_ENC = "biometric_lock_enc"
        private const val KEY_LOGIN_ALERTS = "login_alerts"
        private const val KEY_AUTO_LOCK_TIMEOUT = "auto_lock_timeout"
        private const val KEY_AUTO_LOCK_TIMEOUT_ENC = "auto_lock_timeout_enc"
        private const val KEY_APP_THEME_EXPLICIT = "app_theme_explicit"
        private const val KEY_NOTIFICATIONS_LOG = "notifications_log_json"
        private const val KEY_QUIET_HOURS = "quiet_hours_enabled"
        private const val KEY_REMINDER_STATES = "reminder_states_json"
        private const val KEY_LAST_LOGIN_ALERT_SIG = "last_login_alert_signature"
    }

    fun saveUser(user: UserDto, token: String? = null) {
        val resolvedToken = token ?: user.token
        prefs.edit().apply {
            putBoolean(KEY_IS_LOGGED_IN, true)
            putInt(KEY_USER_ID, user.id)
            putString(KEY_USER_NAME, user.name.orEmpty())
            putString(KEY_USER_EMAIL, user.email)
            if (!user.bio.isNullOrEmpty()) {
                putString(KEY_USER_BIO, user.bio)
            } else {
                remove(KEY_USER_BIO)
            }
            val avatar = user.avatarUrl ?: user.profilePicture
            if (!avatar.isNullOrEmpty()) {
                putString(KEY_USER_AVATAR, avatar)
            } else {
                remove(KEY_USER_AVATAR)
            }
            if (!resolvedToken.isNullOrEmpty()) {
                putString(KEY_AUTH_TOKEN, encryptToken(resolvedToken))
                NetworkConfig.currentAuthToken = resolvedToken
            }
            if (!user.recoveryToken.isNullOrBlank() && user.email.isNotBlank()) {
                putString(deviceRecoveryKey(user.email), encryptToken(user.recoveryToken))
            }
        }.commit()
    }

    private fun deviceRecoveryKey(email: String): String {
        val norm = email.trim().lowercase()
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(norm.toByteArray(StandardCharsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        return "$KEY_DEVICE_RECOVERY_PREFIX${digest.take(32)}"
    }

    fun saveDeviceRecoveryToken(email: String, recoveryToken: String) {
        if (email.isBlank() || recoveryToken.isBlank()) return
        prefs.edit().putString(deviceRecoveryKey(email), encryptToken(recoveryToken)).apply()
    }

    fun getDeviceRecoveryToken(email: String): String? {
        if (email.isBlank()) return null
        val raw = prefs.getString(deviceRecoveryKey(email), null) ?: return null
        return decryptToken(raw)
    }

    fun clearDeviceRecoveryToken(email: String) {
        if (email.isBlank()) return
        prefs.edit().remove(deviceRecoveryKey(email)).apply()
    }

    fun saveUserProfile(profile: UserProfileDto) {
        prefs.edit().apply {
            if (profile.id > 0) putInt(KEY_USER_ID, profile.id)
            if (profile.name.isNotBlank()) putString(KEY_USER_NAME, profile.name)
            if (profile.email.isNotBlank()) putString(KEY_USER_EMAIL, profile.email)
            putString(KEY_USER_BIO, profile.bio.orEmpty())
            val avatar = profile.avatarUrl ?: profile.profilePicture
            if (!avatar.isNullOrEmpty()) {
                putString(KEY_USER_AVATAR, avatar)
            } else {
                remove(KEY_USER_AVATAR)
                remove("saved_profile_picture_url")
            }
            apply()
        }
    }

    fun updateProfile(name: String? = null, bio: String? = null, avatarUrl: String? = null) {
        prefs.edit().apply {
            if (name != null) putString(KEY_USER_NAME, name)
            if (bio != null) putString(KEY_USER_BIO, bio)
            if (avatarUrl != null) putString(KEY_USER_AVATAR, avatarUrl)
            apply()
        }
    }

    val isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_IS_LOGGED_IN, false)

    val currentUserId: Int
        get() = prefs.getInt(KEY_USER_ID, 0)

    val currentUserName: String
        get() = prefs.getString(KEY_USER_NAME, "") ?: ""

    val currentUserEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "") ?: ""

    val currentUserBio: String
        get() = prefs.getString(KEY_USER_BIO, "") ?: ""

    val currentUserAvatar: String
        get() = prefs.getString(KEY_USER_AVATAR, "") ?: ""

    val authToken: String?
        get() {
            val raw = prefs.getString(KEY_AUTH_TOKEN, null) ?: return null
            return decryptToken(raw)
        }

    private fun getOrCreateAesKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Throwable) {
            null
        }
    }

    private fun encryptToken(plainToken: String): String {
        return try {
            val key = getOrCreateAesKey() ?: return plainToken
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainToken.toByteArray(StandardCharsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$ENC_PREFIX$ivB64:$ctB64"
        } catch (_: Throwable) {
            plainToken
        }
    }

    private fun decryptToken(storedValue: String): String? {
        if (!storedValue.startsWith(ENC_PREFIX)) {
            // Migrate legacy unencrypted token transparently when read
            return storedValue
        }
        return try {
            val payload = storedValue.removePrefix(ENC_PREFIX)
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val ct = Base64.decode(parts[1], Base64.NO_WRAP)
            val key = getOrCreateAesKey() ?: return null
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ct), StandardCharsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    var appTheme: String
        get() {
            val raw = prefs.getString(KEY_APP_THEME, "Dark Cyan") ?: "Dark Cyan"
            return when (raw.trim().lowercase()) {
                "light", "light mode" -> "Light Mode"
                "midnight", "midnight navy" -> "Midnight Navy"
                "dark", "dark cyan", "dark mode" -> "Dark Cyan"
                "system", "system default" -> "System Default"
                else -> "Dark Cyan"
            }
        }
        set(value) {
            prefs.edit()
                .putString(KEY_APP_THEME, value)
                .putBoolean(KEY_APP_THEME_EXPLICIT, true)
                .commit()
        }

    val hasExplicitThemeSelection: Boolean
        get() = prefs.getBoolean(KEY_APP_THEME_EXPLICIT, false)

    var notificationsLogJson: String
        get() = prefs.getString(KEY_NOTIFICATIONS_LOG, "[]") ?: "[]"
        set(value) = prefs.edit().putString(KEY_NOTIFICATIONS_LOG, value).apply()

    var quietHoursEnabled: Boolean
        get() = prefs.getBoolean(KEY_QUIET_HOURS, false)
        set(value) = prefs.edit().putBoolean(KEY_QUIET_HOURS, value).apply()

    var reminderStatesJson: String
        get() = prefs.getString(KEY_REMINDER_STATES, "") ?: ""
        set(value) = prefs.edit().putString(KEY_REMINDER_STATES, value).apply()

    var lastLoginAlertSignature: String
        get() = prefs.getString(KEY_LAST_LOGIN_ALERT_SIG, "") ?: ""
        set(value) {
            prefs.edit().putString(KEY_LAST_LOGIN_ALERT_SIG, value).commit()
        }

    var pushNotificationsEnabled: Boolean
        get() = prefs.getBoolean(KEY_PUSH_NOTIFICATIONS, true)
        set(value) = prefs.edit().putBoolean(KEY_PUSH_NOTIFICATIONS, value).apply()

    var factCheckRemindersEnabled: Boolean
        get() = prefs.getBoolean(KEY_FACT_CHECK_REMINDERS, true)
        set(value) = prefs.edit().putBoolean(KEY_FACT_CHECK_REMINDERS, value).apply()

    var weeklySummaryEnabled: Boolean
        get() = prefs.getBoolean(KEY_WEEKLY_SUMMARY, false)
        set(value) = prefs.edit().putBoolean(KEY_WEEKLY_SUMMARY, value).apply()

    var preferredLanguage: String
        get() = prefs.getString(KEY_PREFERRED_LANGUAGE, "English") ?: "English"
        set(value) = prefs.edit().putString(KEY_PREFERRED_LANGUAGE, value).apply()

    var textScale: String
        get() = prefs.getString(KEY_TEXT_SCALE, "Default (100%)") ?: "Default (100%)"
        set(value) = prefs.edit().putString(KEY_TEXT_SCALE, value).apply()

    var biometricLockEnabled: Boolean
        get() {
            val encRaw = prefs.getString(KEY_BIOMETRIC_LOCK_ENC, null)
            if (!encRaw.isNullOrEmpty()) {
                val decoded = decryptToken(encRaw) ?: return false
                // Bind encrypted preference to active user ID when available
                val uid = currentUserId
                return if (decoded.contains(":")) {
                    val parts = decoded.split(":", limit = 2)
                    val storedUid = parts[0].toIntOrNull() ?: 0
                    (uid <= 0 || storedUid == uid) && parts[1] == "true"
                } else {
                    decoded == "true"
                }
            }
            return prefs.getBoolean(KEY_BIOMETRIC_LOCK, false)
        }
        set(value) {
            val uid = currentUserId
            val payload = if (uid > 0) "$uid:$value" else value.toString()
            prefs.edit()
                .putString(KEY_BIOMETRIC_LOCK_ENC, encryptToken(payload))
                .putBoolean(KEY_BIOMETRIC_LOCK, value)
                .commit()
        }

    var loginAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOGIN_ALERTS, true)
        set(value) = prefs.edit().putBoolean(KEY_LOGIN_ALERTS, value).apply()

    var autoLockTimeout: String
        get() {
            val encRaw = prefs.getString(KEY_AUTO_LOCK_TIMEOUT_ENC, null)
            if (!encRaw.isNullOrEmpty()) {
                val decoded = decryptToken(encRaw)
                if (!decoded.isNullOrBlank()) return decoded
            }
            return prefs.getString(KEY_AUTO_LOCK_TIMEOUT, "Immediately") ?: "Immediately"
        }
        set(value) {
            prefs.edit()
                .putString(KEY_AUTO_LOCK_TIMEOUT_ENC, encryptToken(value))
                .putString(KEY_AUTO_LOCK_TIMEOUT, value)
                .commit()
        }

    fun clearSession() {
        prefs.edit().apply {
            remove(KEY_IS_LOGGED_IN)
            remove(KEY_USER_ID)
            remove(KEY_USER_NAME)
            remove(KEY_USER_EMAIL)
            remove(KEY_USER_BIO)
            remove(KEY_USER_AVATAR)
            remove(KEY_AUTH_TOKEN)
            remove("saved_profile_picture_url")
            remove(KEY_LAST_LOGIN_ALERT_SIG)
        }.commit()
        try {
            val cachedAvatar = java.io.File(appContext.filesDir, "truthlens_profile_avatar.jpg")
            if (cachedAvatar.exists()) {
                cachedAvatar.delete()
            }
        } catch (_: Exception) {
        }
        NetworkConfig.currentAuthToken = null
    }

    fun logout() {
        clearSession()
    }
}
