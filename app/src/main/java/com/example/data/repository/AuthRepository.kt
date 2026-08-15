package com.example.data.repository

import com.example.data.db.dao.UserDao
import com.example.data.db.entities.UserEntity
import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.pow

class AuthRepository(private val userDao: UserDao, private val context: Context) {

    private val sessionManager = SessionManager(context)

    init {
        val prefs = context.getSharedPreferences("auth_reset_prefs", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("users_deleted_v2", false)) {
            CoroutineScope(Dispatchers.IO).launch {
                userDao.deleteAllUsers()
            }
            prefs.edit().putBoolean("users_deleted_v2", true).apply()
        }
    }

    suspend fun hasRegisteredUser(): Boolean {
        return userDao.getAnyUser() != null
    }

    fun isSessionValid(): Boolean {
        return sessionManager.isRememberMeEnabled() && sessionManager.isSessionValid()
    }

    fun hasExpiredSession(): Boolean {
        return sessionManager.isRememberMeEnabled() && sessionManager.hasExpiredSession()
    }

    fun getExpirationTimestamp(): Long {
        return sessionManager.getExpirationTimestamp()
    }

    suspend fun restoreSession(): Result<UserEntity> {
        val email = sessionManager.getSavedEmail() ?: return Result.failure(Exception("No saved email found"))
        val passwordRaw = sessionManager.getSavedPassword() ?: return Result.failure(Exception("No saved password found"))
        return loginUser(email, passwordRaw)
    }

    fun clearSession() {
        sessionManager.clearSession()
    }

    fun saveSession(email: String, passwordRaw: String, rememberMe: Boolean, biometricsEnabled: Boolean = false) {
        sessionManager.saveSession(email, passwordRaw, rememberMe, biometricsEnabled)
    }

    fun isBiometricsEnabled(): Boolean {
        return sessionManager.isBiometricsEnabled()
    }

    fun setBiometricsEnabled(enabled: Boolean) {
        sessionManager.setBiometricsEnabled(enabled)
    }

    fun hashPassword(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    suspend fun registerUser(email: String, passwordRaw: String, fullName: String): Result<UserEntity> {
        val existing = userDao.getUserByEmail(email.trim().lowercase())
        if (existing != null) {
            return Result.failure(Exception("An account with this email already exists"))
        }
        val user = UserEntity(
            email = email.trim().lowercase(),
            passwordHash = hashPassword(passwordRaw),
            fullName = fullName.trim(),
            isEmailVerified = true
        )
        val id = userDao.insertUser(user)
        val created = user.copy(id = id)
        return Result.success(created)
    }

    suspend fun loginUser(email: String, passwordRaw: String): Result<UserEntity> {
        val user = userDao.getUserByEmail(email) ?: return Result.failure(Exception("Invalid email or password."))
        val hashed = hashPassword(passwordRaw)
        if (user.passwordHash != hashed) {
            return Result.failure(Exception("Invalid email or password."))
        }
        return Result.success(user)
    }
}
