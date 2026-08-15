package com.example.data.repository

import android.content.Context
import java.util.Calendar

class SessionManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("cash_pl_session_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_ENCRYPTED_EMAIL = "encrypted_email"
        private const val KEY_ENCRYPTED_PASSWORD = "encrypted_password"
        private const val KEY_LOGIN_TIMESTAMP = "login_timestamp"
        private const val KEY_EXPIRATION_TIMESTAMP = "expiration_timestamp"
        private const val KEY_BIOMETRICS_ENABLED = "biometrics_enabled"
    }

    fun saveSession(email: String, passwordRaw: String, rememberMe: Boolean, biometricsEnabled: Boolean = false) {
        val editor = prefs.edit()
        if (rememberMe) {
            val encryptedEmail = SecurityUtils.encrypt(email) ?: ""
            val encryptedPassword = SecurityUtils.encrypt(passwordRaw) ?: ""
            val loginTime = System.currentTimeMillis()
            
            // Calculate exactly 30 days expiration date
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = loginTime
            calendar.add(Calendar.DAY_OF_YEAR, 30)
            val expireTime = calendar.timeInMillis

            editor.putBoolean(KEY_REMEMBER_ME, true)
            editor.putString(KEY_ENCRYPTED_EMAIL, encryptedEmail)
            editor.putString(KEY_ENCRYPTED_PASSWORD, encryptedPassword)
            editor.putLong(KEY_LOGIN_TIMESTAMP, loginTime)
            editor.putLong(KEY_EXPIRATION_TIMESTAMP, expireTime)
            editor.putBoolean(KEY_BIOMETRICS_ENABLED, biometricsEnabled)
        } else {
            editor.putBoolean(KEY_REMEMBER_ME, false)
            editor.remove(KEY_ENCRYPTED_EMAIL)
            editor.remove(KEY_ENCRYPTED_PASSWORD)
            editor.remove(KEY_LOGIN_TIMESTAMP)
            editor.remove(KEY_EXPIRATION_TIMESTAMP)
            editor.remove(KEY_BIOMETRICS_ENABLED)
        }
        editor.apply()
    }

    fun setBiometricsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRICS_ENABLED, enabled).apply()
    }

    fun isBiometricsEnabled(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRICS_ENABLED, false)
    }

    fun isRememberMeEnabled(): Boolean {
        return prefs.getBoolean(KEY_REMEMBER_ME, false)
    }

    fun getSavedEmail(): String? {
        val encrypted = prefs.getString(KEY_ENCRYPTED_EMAIL, null) ?: return null
        return SecurityUtils.decrypt(encrypted)
    }

    fun getSavedPassword(): String? {
        val encrypted = prefs.getString(KEY_ENCRYPTED_PASSWORD, null) ?: return null
        return SecurityUtils.decrypt(encrypted)
    }

    fun getExpirationTimestamp(): Long {
        return prefs.getLong(KEY_EXPIRATION_TIMESTAMP, 0L)
    }

    fun hasExpiredSession(): Boolean {
        if (!prefs.contains(KEY_EXPIRATION_TIMESTAMP)) return false
        return getExpirationTimestamp() <= System.currentTimeMillis()
    }

    fun isSessionValid(): Boolean {
        val expireTime = getExpirationTimestamp()
        return expireTime > System.currentTimeMillis()
    }

    fun clearSession() {
        prefs.edit()
            .putBoolean(KEY_REMEMBER_ME, false)
            .remove(KEY_ENCRYPTED_EMAIL)
            .remove(KEY_ENCRYPTED_PASSWORD)
            .remove(KEY_LOGIN_TIMESTAMP)
            .remove(KEY_EXPIRATION_TIMESTAMP)
            .remove(KEY_BIOMETRICS_ENABLED)
            .apply()
    }
}
