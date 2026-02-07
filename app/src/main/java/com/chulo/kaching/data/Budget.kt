package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Entity representing a category budget.
 * Stores the monthly budget amount for each category per user.
 * Matches Supabase 'budgets' table schema:
 * - id (uuid), user_id (uuid), amount (int8), category (text), month_year (text), created_at, updated_at
 */
@Entity(tableName = "budgets")
@Serializable
data class Budget(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),

    @SerialName("user_id")
    val userId: String = "",

    /** Budget amount in smallest currency unit */
    val amount: Long,

    /** Category ID (e.g., "food", "transport") */
    val category: String,

    /** Month and year in format "YYYY-MM" (e.g., "2026-02") */
    @SerialName("month_year")
    val monthYear: String,

    @SerialName("created_at")
    val createdAt: Long = System.currentTimeMillis(),

    @SerialName("updated_at")
    val updatedAt: Long = System.currentTimeMillis(),

    // Sync tracking
    val isSynced: Boolean = false
) {
    companion object {
        /** Special category ID for the total budget across all categories */
        const val TOTAL_BUDGET_CATEGORY = "_total_budget_"

        /**
         * Gets the current month_year string in "YYYY-MM" format
         */
        fun getCurrentMonthYear(): String {
            val calendar = java.util.Calendar.getInstance()
            val year = calendar.get(java.util.Calendar.YEAR)
            val month = calendar.get(java.util.Calendar.MONTH) + 1 // Calendar.MONTH is 0-indexed
            return String.format(java.util.Locale.US, "%04d-%02d", year, month)
        }

        /**
         * Gets month_year string for a specific date
         */
        fun getMonthYear(timestamp: Long): String {
            val calendar = java.util.Calendar.getInstance()
            calendar.timeInMillis = timestamp
            val year = calendar.get(java.util.Calendar.YEAR)
            val month = calendar.get(java.util.Calendar.MONTH) + 1
            return String.format(java.util.Locale.US, "%04d-%02d", year, month)
        }
    }
}

