package com.chulo.kaching.logic

import android.content.Context
import android.util.Log
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.data.CategoryLabel
import com.chulo.kaching.data.CategoryLabelDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

/**
 * Manages category label collection for on-device ML training.
 * Collects user-confirmed labels to improve the TFLite model.
 */
class CategoryLabelCollector(
    private val context: Context,
    private val labelDao: CategoryLabelDao
) {

    companion object {
        private const val TAG = "LabelCollector"
    }

    /**
     * Records a label from Gemini classification.
     *
     * @param inputText The transaction description
     * @param categoryId The classified category ID
     * @param categoryName The classified category name
     * @param confidence Gemini confidence score
     * @param userConfirmed Whether user confirmed this classification
     */
    suspend fun recordGeminiLabel(
        inputText: String,
        categoryId: String,
        categoryName: String,
        confidence: Float,
        userConfirmed: Boolean = false
    ): Long {
        val label = CategoryLabel(
            inputText = inputText.trim(),
            categoryId = categoryId,
            categoryName = categoryName,
            labelSource = "gemini",
            geminiConfidence = confidence,
            userConfirmed = userConfirmed
        )

        val id = labelDao.insert(label)
        Log.d(TAG, "Recorded Gemini label: $categoryId for '$inputText' (confirmed: $userConfirmed)")
        return id
    }

    /**
     * Records a user correction (when user changes category after Gemini suggestion).
     */
    suspend fun recordUserCorrection(
        inputText: String,
        categoryId: String,
        categoryName: String,
        originalCategoryId: String? = null
    ): Long {
        val label = CategoryLabel(
            inputText = inputText.trim(),
            categoryId = categoryId,
            categoryName = categoryName,
            labelSource = if (originalCategoryId != null) "user_correction" else "manual",
            userConfirmed = true
        )

        val id = labelDao.insert(label)
        Log.d(TAG, "Recorded user correction: $categoryId for '$inputText'")
        return id
    }

    /**
     * Records a manually selected category (user didn't use auto-classify).
     */
    suspend fun recordManualLabel(
        inputText: String,
        categoryId: String,
        categoryName: String
    ): Long {
        val label = CategoryLabel(
            inputText = inputText.trim(),
            categoryId = categoryId,
            categoryName = categoryName,
            labelSource = "manual",
            userConfirmed = true
        )

        val id = labelDao.insert(label)
        Log.d(TAG, "Recorded manual label: $categoryId for '$inputText'")
        return id
    }

    /**
     * Confirms a pending label (user accepted Gemini suggestion).
     */
    suspend fun confirmLabel(labelId: Long) {
        val labels = labelDao.getAllLabels().first()
        val label = labels.find { it.id == labelId.toInt() }

        label?.let {
            labelDao.update(it.copy(userConfirmed = true))
            Log.d(TAG, "Confirmed label ID: $labelId")
        }
    }

    /**
     * Gets the count of confirmed training labels.
     */
    suspend fun getConfirmedLabelCount(): Int {
        return labelDao.getConfirmedLabelCount()
    }

    /**
     * Gets the total label count.
     */
    suspend fun getTotalLabelCount(): Int {
        return labelDao.getLabelCount()
    }

    /**
     * Gets all confirmed labels for training.
     */
    suspend fun getTrainingData(): List<CategoryLabel> {
        return labelDao.getConfirmedLabelsSync()
    }

    /**
     * Gets category distribution flow for training data analysis.
     */
    fun getCategoryDistribution(): Flow<List<com.chulo.kaching.data.CategoryDistribution>> {
        return labelDao.getCategoryDistribution()
    }

    /**
     * Exports training data to JSON format for external training.
     */
    suspend fun exportTrainingDataJson(): String {
        val labels = getTrainingData()
        val jsonArray = org.json.JSONArray()

        labels.forEach { label ->
            val jsonObj = org.json.JSONObject().apply {
                put("text", label.inputText)
                put("category_id", label.categoryId)
                put("category_name", label.categoryName)
                put("source", label.labelSource)
                put("timestamp", label.timestamp)
            }
            jsonArray.put(jsonObj)
        }

        return jsonArray.toString(2)
    }

    /**
     * Checks if we have enough data to start training.
     */
    suspend fun isReadyForTraining(): Boolean {
        val count = getConfirmedLabelCount()
        val distribution = labelDao.getCategoryDistribution().first()

        // Need at least 50 total samples
        if (count < TFLiteCategoryClassifier.MIN_TRAINING_SAMPLES) {
            return false
        }

        // Need at least 3 samples per category for at least 3 categories
        val validCategories = distribution.count { it.count >= TFLiteCategoryClassifier.MIN_SAMPLES_PER_CATEGORY }
        return validCategories >= 3
    }

    /**
     * Gets training readiness status.
     */
    suspend fun getTrainingStatus(): TrainingStatus {
        val confirmedCount = getConfirmedLabelCount()
        val totalCount = getTotalLabelCount()
        val distribution = labelDao.getCategoryDistribution().first()

        val validCategories = distribution.count { it.count >= TFLiteCategoryClassifier.MIN_SAMPLES_PER_CATEGORY }
        val isReady = isReadyForTraining()

        return TrainingStatus(
            confirmedLabels = confirmedCount,
            totalLabels = totalCount,
            categoriesWithEnoughData = validCategories,
            requiredSamples = TFLiteCategoryClassifier.MIN_TRAINING_SAMPLES,
            isReadyForTraining = isReady
        )
    }

    /**
     * Training status data class.
     */
    data class TrainingStatus(
        val confirmedLabels: Int,
        val totalLabels: Int,
        val categoriesWithEnoughData: Int,
        val requiredSamples: Int,
        val isReadyForTraining: Boolean
    ) {
        val progress: Float get() = (confirmedLabels.toFloat() / requiredSamples).coerceAtMost(1f)

        val statusMessage: String get() = when {
            isReadyForTraining -> "✅ Ready for training!"
            confirmedLabels < requiredSamples ->
                "📊 Collected $confirmedLabels/$requiredSamples samples"
            categoriesWithEnoughData < 3 ->
                "📁 Need more variety (${categoriesWithEnoughData}/3 categories)"
            else -> "📊 Collecting training data..."
        }
    }
}

