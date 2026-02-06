package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity for collecting labeled training data for on-device TFLite model.
 * Stores user-confirmed category labels to train the local classifier.
 *
 * Data Flow:
 * 1. User makes a transaction with category selection
 * 2. If Gemini suggested the category, record with labelSource="gemini"
 * 3. If user corrected the category, record with labelSource="user_correction"
 * 4. If user manually selected, record with labelSource="manual"
 * 5. High-quality labels are synced to global_training_labels for community learning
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

    /** Source: "gemini", "user_correction", "manual", "global_import" */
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
    val isDeleted: Boolean = false,

    /** Whether this label has been uploaded to global_training_labels */
    val uploadedToGlobal: Boolean = false
)

