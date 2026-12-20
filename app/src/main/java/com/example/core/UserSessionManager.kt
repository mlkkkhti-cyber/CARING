package com.example.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class UserSession(
    val userId: String,
    val username: String,
    val isGuest: Boolean = false,
    val email: String? = null
)

object UsernameValidator {
    const val MIN_DIGITS = 2
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 28

    fun countDigits(username: String): Int = username.count { it.isDigit() }

    fun isValid(username: String): Boolean {
        val trimmed = username.trim()
        if (trimmed.length < MIN_LENGTH || trimmed.length > MAX_LENGTH) return false
        if (!trimmed.matches(Regex("^[a-zA-Z0-9_\\-\\s]+$"))) return false
        return countDigits(trimmed) >= MIN_DIGITS
    }

    fun getValidationError(username: String): String? {
        val trimmed = username.trim()
        if (trimmed.isEmpty()) return "Please enter a username."
        if (trimmed.length < MIN_LENGTH) return "Username must be at least $MIN_LENGTH characters."
        if (trimmed.length > MAX_LENGTH) return "Username cannot exceed $MAX_LENGTH characters."
        if (!trimmed.matches(Regex("^[a-zA-Z0-9_\\-\\s]+$"))) return "Only letters, numbers, hyphens and underscores allowed."
        val digits = countDigits(trimmed)
        if (digits < MIN_DIGITS) {
            val needed = MIN_DIGITS - digits
            return "Username must contain at least $MIN_DIGITS numbers ($needed more needed, e.g. Racer99, Apex07)."
        }
        return null
    }

    fun generateGuestUsername(): String {
        val randomNum = (10..99).random()
        return "Guest_$randomNum"
    }

    fun generateRandomSpotterUsername(): String {
        val prefixes = listOf("Spotter", "Apex", "Racer", "Turbo", "Veloce", "Torque", "Carbon", "Drift")
        val randomPrefix = prefixes.random()
        val randomNum = (10..99).random()
        return "$randomPrefix$randomNum"
    }

    fun ensureTwoDigits(name: String): String {
        val trimmed = name.trim().filter { it.isLetterOrDigit() || it == '_' }.take(20)
        val digits = countDigits(trimmed)
        return when {
            digits >= MIN_DIGITS -> trimmed
            digits == 1 -> "${trimmed}${(0..9).random()}"
            else -> "${trimmed.ifBlank { "Spotter" }}${(10..99).random()}"
        }
    }
}

class UserSessionManager(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        "caring_user_session_prefs",
        Context.MODE_PRIVATE
    )

    private val _sessionFlow = MutableStateFlow<UserSession?>(loadStoredSession())
    val sessionFlow: StateFlow<UserSession?> = _sessionFlow.asStateFlow()

    fun getActiveSession(): UserSession? = _sessionFlow.value

    private fun loadStoredSession(): UserSession? {
        val uid = prefs.getString("user_id", null) ?: return null
        val username = prefs.getString("username", null) ?: return null
        val isGuest = prefs.getBoolean("is_guest", false)
        val email = prefs.getString("email", null)
        return UserSession(
            userId = uid,
            username = username,
            isGuest = isGuest,
            email = email
        )
    }

    fun saveSession(session: UserSession) {
        prefs.edit()
            .putString("user_id", session.userId)
            .putString("username", session.username)
            .putBoolean("is_guest", session.isGuest)
            .putString("email", session.email)
            .apply()
        _sessionFlow.value = session
    }

    fun loginWithUsername(username: String): Result<UserSession> {
        val error = UsernameValidator.getValidationError(username)
        if (error != null) {
            return Result.failure(IllegalArgumentException(error))
        }
        val cleanName = username.trim()
        val cleanUid = "usr_" + cleanName.lowercase().replace(Regex("[^a-z0-9_]"), "_")
        val session = UserSession(
            userId = cleanUid,
            username = cleanName,
            isGuest = false,
            email = null
        )
        saveSession(session)
        return Result.success(session)
    }

    fun loginAsGuest(): UserSession {
        val guestName = UsernameValidator.generateGuestUsername()
        val guestUid = "guest_" + System.currentTimeMillis().toString().takeLast(6)
        val session = UserSession(
            userId = guestUid,
            username = guestName,
            isGuest = true,
            email = null
        )
        saveSession(session)
        return session
    }

    fun loginWithGoogle(uid: String, displayName: String?, email: String?): UserSession {
        val baseName = displayName?.takeIf { it.isNotBlank() }
            ?: email?.substringBefore("@")?.takeIf { it.isNotBlank() }
            ?: "Spotter"
        val validName = UsernameValidator.ensureTwoDigits(baseName)
        val session = UserSession(
            userId = uid,
            username = validName,
            isGuest = false,
            email = email
        )
        saveSession(session)
        return session
    }

    fun clearSession() {
        prefs.edit().clear().apply()
        _sessionFlow.value = null
    }
}
