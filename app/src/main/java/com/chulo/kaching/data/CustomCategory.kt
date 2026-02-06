package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity for user-defined custom categories.
 * These categories are created by users and stored in the local database.
 */
@Entity(tableName = "custom_categories")
data class CustomCategory(
    @PrimaryKey
    val id: String,  // UUID string

    /** Display name of the category */
    val name: String,

    /** Resource ID of the selected icon (e.g., R.drawable.ic_cat_star) - deprecated, use iconEmoji */
    val iconResId: Int = 0,

    /** Emoji icon for the category (e.g., "☕", "🍕") */
    val iconEmoji: String? = null,

    /** Whether this is an expense category (true) or income category (false) */
    val isExpense: Boolean,

    /**
     * Parent expense group for expense categories:
     * - "daily" = Daily Expenses
     * - "incidental" = Incidental Expenses
     * - "fixed" = Fixed Expenses
     * - "investment" = Investment
     * - null for income categories
     */
    val parentGroup: String? = null,

    /** Color hex string (e.g., "#FF5722") */
    val colorHex: String = "#9E9E9E",

    /** Timestamp when category was created */
    val createdAt: Long = System.currentTimeMillis(),

    // Sync fields for future cloud sync
    val userId: String? = null,
    val isDeleted: Boolean = false
)
