package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity for collecting labeled training data for on-device TFLite model.
 * Stores user-confirmed category labels to train the local classifier.
 */
@Entity(tableName = "category_labels")
data class CategoryLabel(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    /** The input text (transaction description/content) */
    val inputText: String,

    /** The confirmed category ID (e.g., "food", "transport") */
    val categoryId: String,

    /** Category name for display purposes */
    val categoryName: String,

    /** Source: "gemini", "user_correction", "manual" */
    val labelSource: String,

    /** Gemini confidence score when applicable (0.0 - 1.0) */
    val geminiConfidence: Float? = null,

    /** Whether user confirmed/corrected this label */
    val userConfirmed: Boolean = false,

    /** Timestamp when the label was created */
    val timestamp: Long = System.currentTimeMillis(),

    // Sync Fields
    val remoteId: String? = null,
    val userId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

