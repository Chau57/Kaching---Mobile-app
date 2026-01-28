package com.chulo.kaching.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UserPreferences - Manages user profile data locally
 * Stores username, display name, and email using SharedPreferences
 */
object UserPreferences {
    private const val PREFS_NAME = "kaching_user_prefs"
    private const val KEY_USERNAME = "username"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_EMAIL = "email"

    private val _displayName = MutableStateFlow("Chulo User")
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Initialize preferences and load saved values
     */
    fun init(context: Context) {
        val prefs = getPrefs(context)
        _displayName.value = prefs.getString(KEY_DISPLAY_NAME, "Chulo User") ?: "Chulo User"
    }

    /**
     * Get the display name (username shown on home screen)
     */
    fun getDisplayName(context: Context): String {
        return getPrefs(context).getString(KEY_DISPLAY_NAME, "Chulo User") ?: "Chulo User"
    }

    /**
     * Set the display name
     */
    fun setDisplayName(context: Context, name: String) {
        getPrefs(context).edit().putString(KEY_DISPLAY_NAME, name).apply()
        _displayName.value = name
    }

    /**
     * Get the username (login name)
     */
    fun getUsername(context: Context): String {
        return getPrefs(context).getString(KEY_USERNAME, "") ?: ""
    }

    /**
     * Set the username
     */
    fun setUsername(context: Context, username: String) {
        getPrefs(context).edit().putString(KEY_USERNAME, username).apply()
    }

    /**
     * Get the email
     */
    fun getEmail(context: Context): String {
        return getPrefs(context).getString(KEY_EMAIL, "") ?: ""
    }

    /**
     * Set the email
     */
    fun setEmail(context: Context, email: String) {
        getPrefs(context).edit().putString(KEY_EMAIL, email).apply()
    }

    /**
     * Save all user profile data at once
     */
    fun saveProfile(context: Context, displayName: String, username: String, email: String) {
        getPrefs(context).edit()
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_USERNAME, username)
            .putString(KEY_EMAIL, email)
            .apply()
        _displayName.value = displayName
    }

    /**
     * Clear all user data
     */
    fun clear(context: Context) {
        getPrefs(context).edit().clear().apply()
        _displayName.value = "Chulo User"
    }
}

