package com.chulo.kaching.util

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * UserPreferences - Manages user profile data locally as a cache
 * Stores username, display name, email, Google account, and new transactions tracking using SharedPreferences
 *
 * IMPORTANT: This is a LOCAL CACHE only. The source of truth is always Supabase/Room.
 * Call syncFromProfile() after login to update cached values.
 */
object UserPreferences {
    private const val PREFS_NAME = "kaching_user_prefs"
    private const val KEY_USERNAME = "username"
    private const val KEY_DISPLAY_NAME = "display_name"
    private const val KEY_EMAIL = "email"
    private const val KEY_AVATAR_URL = "avatar_url"
    private const val KEY_USER_ID = "user_id"
    private const val KEY_LAST_VIEWED_TRANSACTIONS = "last_viewed_transactions_timestamp"
    private const val KEY_GOOGLE_ID = "google_id"
    private const val KEY_GOOGLE_EMAIL = "google_email"
    private const val KEY_GOOGLE_DISPLAY_NAME = "google_display_name"
    private const val KEY_GOOGLE_PHOTO_URL = "google_photo_url"
    private const val KEY_IS_GOOGLE_LINKED = "is_google_linked"
    private const val KEY_VIEWED_TRANSACTION_IDS = "viewed_transaction_ids"
    private const val KEY_DISMISSED_BUDGET_ALERTS = "dismissed_budget_alerts" 
    private const val KEY_PENDING_GOOGLE_LINK_USER_ID = "pending_google_link_user_id" 

    // Default value when no user is logged in
    private const val DEFAULT_DISPLAY_NAME = "Guest"

    private val _displayName = MutableStateFlow(DEFAULT_DISPLAY_NAME)
    val displayName: StateFlow<String> = _displayName.asStateFlow()

    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _email = MutableStateFlow<String?>(null)
    val email: StateFlow<String?> = _email.asStateFlow()

    private val _avatarUrl = MutableStateFlow<String?>(null)
    val avatarUrl: StateFlow<String?> = _avatarUrl.asStateFlow()

    private val _userId = MutableStateFlow<String?>(null)
    val userId: StateFlow<String?> = _userId.asStateFlow()

    /**
     * Get the current user ID from SharedPreferences.
     * Used as a fallback when AuthRepository.currentUserId is null (e.g., in background services).
     */
    fun getUserId(context: Context): String? {
        return getPrefs(context).getString(KEY_USER_ID, null)
    }

    private val _isGoogleLinked = MutableStateFlow(false)
    val isGoogleLinked: StateFlow<Boolean> = _isGoogleLinked.asStateFlow()

    private val _googleEmail = MutableStateFlow<String?>(null)
    val googleEmail: StateFlow<String?> = _googleEmail.asStateFlow()

    private val _googlePhotoUrl = MutableStateFlow<String?>(null)
    val googlePhotoUrl: StateFlow<String?> = _googlePhotoUrl.asStateFlow()

    // Track viewed transaction IDs - transactions in this set are no longer "new"
    private val _viewedTransactionIds = MutableStateFlow<Set<Int>>(emptySet())
    val viewedTransactionIds: StateFlow<Set<Int>> = _viewedTransactionIds.asStateFlow()

    // Track dismissed budget alerts
    private val _dismissedBudgetAlerts = MutableStateFlow<Set<String>>(emptySet())
    val dismissedBudgetAlerts: StateFlow<Set<String>> = _dismissedBudgetAlerts.asStateFlow()

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    /**
     * Initialize preferences and load saved values
     */
    fun init(context: Context) {
        val prefs = getPrefs(context)
        _userId.value = prefs.getString(KEY_USER_ID, null)
        _displayName.value = prefs.getString(KEY_DISPLAY_NAME, DEFAULT_DISPLAY_NAME) ?: DEFAULT_DISPLAY_NAME
        _username.value = prefs.getString(KEY_USERNAME, "") ?: ""
        _email.value = prefs.getString(KEY_EMAIL, null)
        _avatarUrl.value = prefs.getString(KEY_AVATAR_URL, null)
        _isGoogleLinked.value = prefs.getBoolean(KEY_IS_GOOGLE_LINKED, false)
        _googleEmail.value = prefs.getString(KEY_GOOGLE_EMAIL, null)
        _googlePhotoUrl.value = prefs.getString(KEY_GOOGLE_PHOTO_URL, null)

        // Load viewed transaction IDs
        val idsString = prefs.getString(KEY_VIEWED_TRANSACTION_IDS, "") ?: ""
        _viewedTransactionIds.value = if (idsString.isNotEmpty()) {
            idsString.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        } else {
            emptySet()
        }

        // Load dismissed budget alerts
        val alertsString = prefs.getString(KEY_DISMISSED_BUDGET_ALERTS, "") ?: ""
        _dismissedBudgetAlerts.value = if (alertsString.isNotEmpty()) {
            alertsString.split(",").toSet()
        } else {
            emptySet()
        }
    }

    /**
     * Get the display name (username shown on home screen)
     */
    fun getDisplayName(context: Context): String {
        return getPrefs(context).getString(KEY_DISPLAY_NAME, DEFAULT_DISPLAY_NAME) ?: DEFAULT_DISPLAY_NAME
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
        _username.value = username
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
        _email.value = email
    }

    /**
     * Set the avatar URL
     */
    fun setAvatarUrl(context: Context, url: String?) {
        getPrefs(context).edit().putString(KEY_AVATAR_URL, url).apply()
        _avatarUrl.value = url
    }

    /**
     * Save all user profile data at once (called after successful login)
     */
    fun saveProfile(
        context: Context,
        userId: String,
        displayName: String,
        username: String,
        email: String,
        avatarUrl: String? = null,
        googleEmail: String? = null
    ) {
        val isLinked = googleEmail != null
        getPrefs(context).edit()
            .putString(KEY_USER_ID, userId)
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_USERNAME, username)
            .putString(KEY_EMAIL, email)
            .putString(KEY_AVATAR_URL, avatarUrl)
            .putBoolean(KEY_IS_GOOGLE_LINKED, isLinked)
            .putString(KEY_GOOGLE_EMAIL, googleEmail)
            .putString(KEY_GOOGLE_PHOTO_URL, if (isLinked) avatarUrl else null)
            .apply()
        _userId.value = userId
        _displayName.value = displayName
        _username.value = username
        _email.value = email
        _avatarUrl.value = avatarUrl
        _isGoogleLinked.value = isLinked
        _googleEmail.value = googleEmail
        _googlePhotoUrl.value = if (isLinked) avatarUrl else null
    }

    /**
     * Convenience overload that doesn't require userId (for backward compatibility)
     */
    fun saveProfile(context: Context, displayName: String, username: String, email: String) {
        getPrefs(context).edit()
            .putString(KEY_DISPLAY_NAME, displayName)
            .putString(KEY_USERNAME, username)
            .putString(KEY_EMAIL, email)
            .apply()
        _displayName.value = displayName
        _username.value = username
        _email.value = email
    }

    /**
     * Clear all user data (called on logout)
     */
    fun clear(context: Context) {
        getPrefs(context).edit().clear().apply()
        _userId.value = null
        _displayName.value = DEFAULT_DISPLAY_NAME
        _username.value = ""
        _email.value = null
        _avatarUrl.value = null
        _isGoogleLinked.value = false
        _googleEmail.value = null
        _googlePhotoUrl.value = null
        _viewedTransactionIds.value = emptySet()
        _dismissedBudgetAlerts.value = emptySet()
    }

    // ==================== NEW TRANSACTIONS TRACKING ====================

    /**
     * Get the timestamp of last time user viewed new transactions
     */
    fun getLastViewedTransactionsTimestamp(context: Context): Long {
        return getPrefs(context).getLong(KEY_LAST_VIEWED_TRANSACTIONS, 0L)
    }

    /**
     * Update the last viewed timestamp to current time
     * Called when user opens NewTransactionsScreen
     */
    fun markTransactionsAsViewed(context: Context) {
        getPrefs(context).edit()
            .putLong(KEY_LAST_VIEWED_TRANSACTIONS, System.currentTimeMillis())
            .apply()
    }

    /**
     * Mark a single transaction as viewed (no longer "new")
     * Called when user taps on a transaction to edit
     */
    fun markTransactionAsViewed(context: Context, transactionId: Int) {
        val newSet = _viewedTransactionIds.value + transactionId
        _viewedTransactionIds.value = newSet
        saveViewedTransactionIds(context, newSet)
    }

    /**
     * Mark multiple transactions as viewed
     * Called when user opens NewTransactionsScreen
     */
    fun markTransactionsAsViewed(context: Context, transactionIds: List<Int>) {
        val newSet = _viewedTransactionIds.value + transactionIds.toSet()
        _viewedTransactionIds.value = newSet
        saveViewedTransactionIds(context, newSet)
    }

    /**
     * Check if a transaction is new (not yet viewed)
     */
    fun isTransactionNew(transactionId: Int, timestamp: Long, lastViewedTimestamp: Long): Boolean {
        // Transaction is new if it was created after last viewed AND not in viewed set
        return timestamp > lastViewedTimestamp && transactionId !in _viewedTransactionIds.value
    }

    /**
     * Get the set of viewed transaction IDs
     */
    fun getViewedTransactionIds(context: Context): Set<Int> {
        val idsString = getPrefs(context).getString(KEY_VIEWED_TRANSACTION_IDS, "") ?: ""
        return if (idsString.isNotEmpty()) {
            idsString.split(",").mapNotNull { it.toIntOrNull() }.toSet()
        } else {
            emptySet()
        }
    }

    private fun saveViewedTransactionIds(context: Context, ids: Set<Int>) {
        getPrefs(context).edit()
            .putString(KEY_VIEWED_TRANSACTION_IDS, ids.joinToString(","))
            .apply()
    }

    // ==================== BUDGET ALERTS ====================

    /**
     * Dismiss a budget alert
     */
    fun dismissBudgetAlert(context: Context, key: String) {
        val newSet = _dismissedBudgetAlerts.value + key
        _dismissedBudgetAlerts.value = newSet
        saveDismissedBudgetAlerts(context, newSet)
    }

    private fun saveDismissedBudgetAlerts(context: Context, alerts: Set<String>) {
        getPrefs(context).edit()
            .putString(KEY_DISMISSED_BUDGET_ALERTS, alerts.joinToString(","))
            .apply()
    }

    // ==================== GOOGLE ACCOUNT LINKING ====================

    /**
     * Save Google account info after successful linking
     */
    fun linkGoogleAccount(
        context: Context,
        googleId: String,
        email: String,
        displayName: String?,
        photoUrl: String?
    ) {
        getPrefs(context).edit()
            .putString(KEY_GOOGLE_ID, googleId)
            .putString(KEY_GOOGLE_EMAIL, email)
            .putString(KEY_GOOGLE_DISPLAY_NAME, displayName)
            .putString(KEY_GOOGLE_PHOTO_URL, photoUrl)
            .putBoolean(KEY_IS_GOOGLE_LINKED, true)
            .apply()

        _isGoogleLinked.value = true
        _googleEmail.value = email
        _googlePhotoUrl.value = photoUrl

        // Optionally update display name if not set
        if (displayName != null && getDisplayName(context) == DEFAULT_DISPLAY_NAME) {
            setDisplayName(context, displayName)
        }
    }

    /**
     * Unlink Google account
     */
    fun unlinkGoogleAccount(context: Context) {
        getPrefs(context).edit()
            .remove(KEY_GOOGLE_ID)
            .remove(KEY_GOOGLE_EMAIL)
            .remove(KEY_GOOGLE_DISPLAY_NAME)
            .remove(KEY_GOOGLE_PHOTO_URL)
            .putBoolean(KEY_IS_GOOGLE_LINKED, false)
            .apply()

        _isGoogleLinked.value = false
        _googleEmail.value = null
        _googlePhotoUrl.value = null
    }

    /**
     * Get Google ID for Supabase sync
     */
    fun getGoogleId(context: Context): String? {
        return getPrefs(context).getString(KEY_GOOGLE_ID, null)
    }

    /**
     * Check if Google account is linked
     */
    fun isGoogleAccountLinked(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_IS_GOOGLE_LINKED, false)
    }

    // ==================== PENDING GOOGLE LINK ====================
    // Used for the "Link Google" flow: save current userId before sign-out,
    // then after Google OAuth, link the Google email to this user.

    /**
     * Save the current user ID before signing out for Google link flow.
     * After Google OAuth completes, we'll link the Google email to this user.
     */
    fun setPendingGoogleLink(context: Context, userId: String) {
        getPrefs(context).edit()
            .putString(KEY_PENDING_GOOGLE_LINK_USER_ID, userId)
            .apply()
        android.util.Log.d("UserPreferences", "Set pending Google link for userId: $userId")
    }

    /**
     * Get the pending user ID that wants to link Google.
     * Returns null if no pending link request.
     */
    fun getPendingGoogleLink(context: Context): String? {
        return getPrefs(context).getString(KEY_PENDING_GOOGLE_LINK_USER_ID, null)
    }

    /**
     * Clear the pending Google link state (after processing or on cancel).
     */
    fun clearPendingGoogleLink(context: Context) {
        getPrefs(context).edit()
            .remove(KEY_PENDING_GOOGLE_LINK_USER_ID)
            .apply()
        android.util.Log.d("UserPreferences", "Cleared pending Google link")
    }
}

