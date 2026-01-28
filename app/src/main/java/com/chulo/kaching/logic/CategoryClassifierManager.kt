package com.chulo.kaching.logic

import android.content.Context
import android.util.Log
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.data.CategoryLabelDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Unified Category Classifier Manager.
 * Orchestrates between on-device TFLite model and cloud Gemini API.
 * Strategy: Try TFLite first (fast, offline) -> Fall back to Gemini (accurate, online)
 */
class CategoryClassifierManager(
    private val context: Context,
    private val labelDao: CategoryLabelDao
) {

    companion object {
        private const val TAG = "ClassifierManager"
        const val CONFIDENCE_THRESHOLD = 0.7f
    }

    private val geminiClassifier = GeminiCategoryClassifier(context)
    private val tfliteClassifier = TFLiteCategoryClassifier(context)
    private val labelCollector = CategoryLabelCollector(context, labelDao)

    private var isTFLiteReady = false

    /**
     * Classification result with source information.
     */
    data class ClassificationResult(
        val categoryId: String,
        val categoryName: String,
        val confidence: Float,
        val source: ClassificationSource,
        val reasoning: String? = null,
        val isConfident: Boolean
    ) {
        companion object {
            fun uncategorized(reason: String = "Classification failed"): ClassificationResult {
                return ClassificationResult(
                    categoryId = GeminiCategoryClassifier.UNCATEGORIZED_ID,
                    categoryName = GeminiCategoryClassifier.UNCATEGORIZED_NAME,
                    confidence = 0f,
                    source = ClassificationSource.FALLBACK,
                    reasoning = reason,
                    isConfident = false
                )
            }
        }
    }

    enum class ClassificationSource {
        RULES,    // Quick keyword rules
        TFLITE,   // On-device model
        GEMINI,   // Cloud API
        FALLBACK  // Failed/uncategorized
    }

    /**
     * Quick rules for instant keyword-based classification.
     * These bypass ML entirely for obvious cases.
     */
    private val QUICK_RULES: Map<List<String>, String> = mapOf(
        listOf("grab", "gojek", "uber", "taxi", "xe om", "be", "xanh sm") to "transport",
        listOf("shopee", "lazada", "tiki", "sendo", "amazon") to "shopping",
        listOf("dien", "nuoc", "internet", "wifi", "gas", "fpt", "vnpt", "viettel") to "bills",
        listOf("netflix", "spotify", "youtube", "game", "steam", "cgv", "lotte") to "entertainment",
        listOf("highlands", "starbucks", "phuc long", "the coffee house") to "food"
    )

    /**
     * Attempts quick classification using keyword rules.
     * Returns null if no rule matches.
     */
    private fun quickClassify(text: String): ClassificationResult? {
        val lower = text.lowercase()
        for ((keywords, categoryId) in QUICK_RULES) {
            if (keywords.any { lower.contains(it) }) {
                val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == categoryId }
                return ClassificationResult(
                    categoryId = categoryId,
                    categoryName = category?.name ?: categoryId,
                    confidence = 0.95f,
                    source = ClassificationSource.RULES,
                    isConfident = true
                )
            }
        }
        return null
    }

    /**
     * Initializes the classifier manager.
     * Attempts to load the on-device TFLite model.
     */
    suspend fun initialize() {
        isTFLiteReady = tfliteClassifier.initialize()
        Log.d(TAG, "TFLite model ready: $isTFLiteReady")
    }

    /**
     * Classifies transaction text using the best available method.
     *
     * Strategy:
     * 1. If TFLite model is ready, try it first (fast, offline)
     * 2. If TFLite confidence is low or not available, use Gemini (accurate, online)
     * 3. If both fail, return uncategorized
     *
     * @param text Transaction description to classify
     * @param preferOnline Force using Gemini even if TFLite is available
     */
    private val cache = android.util.LruCache<String, ClassificationResult>(100)

    /**
     * Classifies transaction text using the best available method.
     *
     * @param text Transaction description to classify
     * @param preferOnline Force using Gemini even if TFLite is available
     * @param allowGemini Whether to allow calling Gemini API (online)
     */
    suspend fun classifyTransaction(
        text: String,
        preferOnline: Boolean = false,
        allowGemini: Boolean = true
    ): ClassificationResult = withContext(Dispatchers.IO) {

        if (text.isBlank()) {
            return@withContext ClassificationResult.uncategorized("Empty text")
        }

        // Check cache first
        synchronized(cache) {
            cache.get(text)
        }?.let { cachedResult ->
            Log.d(TAG, "Cache hit for: $text")
            return@withContext cachedResult
        }

        // Strategy 0: Quick keyword rules (instant, zero-cost)
        quickClassify(text)?.let { result ->
            Log.d(TAG, "Quick rules classification: ${result.categoryId}")
            // Cache rule results too
            synchronized(cache) { cache.put(text, result) }
            return@withContext result
        }

        // Strategy 1: Try TFLite first (unless preferOnline)
        if (!preferOnline && isTFLiteReady) {
            val tfliteResult = tfliteClassifier.classifyTransaction(text)
            val result = tfliteResult.getOrNull()

            if (result != null && result.isConfident) {
                Log.d(TAG, "TFLite classification: ${result.categoryId} (${result.confidence})")
                val finalResult = ClassificationResult(
                    categoryId = result.categoryId,
                    categoryName = result.categoryName,
                    confidence = result.confidence,
                    source = ClassificationSource.TFLITE,
                    isConfident = true
                )
                synchronized(cache) { cache.put(text, finalResult) }
                return@withContext finalResult
            }

            if (result != null) {
                Log.d(TAG, "TFLite confidence too low (${result.confidence})")
            }
        }

        // Strategy 2: Try Gemini API (if allowed)
        if (allowGemini && geminiClassifier.isApiKeyConfigured()) {
            Log.d(TAG, "Calling Gemini API for text: $text")
            val geminiResult = geminiClassifier.classifyTransaction(text)
            val result = geminiResult.getOrNull()

            if (result != null) {
                val isConfident = result.confidence >= CONFIDENCE_THRESHOLD
                Log.d(TAG, "Gemini classification: ${result.categoryId} (${result.confidence}), isConfident=$isConfident")

                // Apply Vietnamese Language Filter fallback if result is undefined
                val finalCategoryId = if (result.categoryId == "undefined" || result.categoryId == "general" || result.categoryId == "other") {
                    val filteredCategory = LanguageFilter.classifyWithFallback(text, result.categoryId)
                    Log.d(TAG, "Vietnamese filter applied: $filteredCategory")
                    filteredCategory
                } else if (isConfident) {
                    result.categoryId
                } else {
                    GeminiCategoryClassifier.UNCATEGORIZED_ID
                }

                val finalCategoryName = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == finalCategoryId }?.name
                    ?: if (isConfident) result.categoryName else GeminiCategoryClassifier.UNCATEGORIZED_NAME

                val finalResult = ClassificationResult(
                    categoryId = finalCategoryId,
                    categoryName = finalCategoryName,
                    confidence = result.confidence,
                    source = ClassificationSource.GEMINI,
                    reasoning = result.reasoning,
                    isConfident = isConfident || finalCategoryId != "undefined"
                )
                synchronized(cache) { cache.put(text, finalResult) }
                return@withContext finalResult
            }

            // Log the error
            geminiResult.exceptionOrNull()?.let { e ->
                Log.e(TAG, "Gemini classification failed: ${e.message}", e)
            }
        } else {
            Log.w(TAG, "Gemini API key not configured")
        }

        // Strategy 3: Try Language Filter as last resort before fallback
        val vietnameseResult = LanguageFilter.classifyByKeywords(text)
        if (vietnameseResult != null) {
            val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == vietnameseResult }
            val finalResult = ClassificationResult(
                categoryId = vietnameseResult,
                categoryName = category?.name ?: vietnameseResult,
                confidence = 0.75f,
                source = ClassificationSource.RULES,
                reasoning = "Vietnamese keyword match",
                isConfident = true
            )
            synchronized(cache) { cache.put(text, finalResult) }
            return@withContext finalResult
        }

        // Strategy 4: Fallback
        Log.w(TAG, "All classifiers failed, returning uncategorized")
        ClassificationResult.uncategorized("No classifier available")
    }

    /**
     * Records the final classification for training purposes.
     * Call this when user saves the transaction.
     *
     * @param inputText Original transaction text
     * @param finalCategoryId The category ID that was actually used
     * @param finalCategoryName The category name that was actually used
     * @param suggestedCategoryId The category ID that was suggested by classifier
     * @param classificationSource Which classifier made the suggestion
     * @param confidence The classifier's confidence score
     */
    suspend fun recordClassification(
        inputText: String,
        finalCategoryId: String,
        finalCategoryName: String,
        suggestedCategoryId: String?,
        classificationSource: ClassificationSource,
        confidence: Float
    ) {
        try {
            val userAccepted = suggestedCategoryId == finalCategoryId

            when {
                // User accepted classifier suggestion
                userAccepted && classificationSource == ClassificationSource.GEMINI -> {
                    labelCollector.recordGeminiLabel(
                        inputText = inputText,
                        categoryId = finalCategoryId,
                        categoryName = finalCategoryName,
                        confidence = confidence,
                        userConfirmed = true
                    )
                }
                // User corrected classifier suggestion
                suggestedCategoryId != null && !userAccepted -> {
                    labelCollector.recordUserCorrection(
                        inputText = inputText,
                        categoryId = finalCategoryId,
                        categoryName = finalCategoryName,
                        originalCategoryId = suggestedCategoryId
                    )
                }
                // Manual selection (no auto-classify used)
                else -> {
                    labelCollector.recordManualLabel(
                        inputText = inputText,
                        categoryId = finalCategoryId,
                        categoryName = finalCategoryName
                    )
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to record classification", e)
        }
    }

    /**
     * Gets the current training status.
     */
    suspend fun getTrainingStatus(): CategoryLabelCollector.TrainingStatus {
        return labelCollector.getTrainingStatus()
    }

    /**
     * Checks if Gemini API is configured.
     */
    fun isGeminiConfigured(): Boolean = geminiClassifier.isApiKeyConfigured()

    /**
     * Checks if TFLite model is ready.
     */
    fun isTFLiteModelReady(): Boolean = isTFLiteReady

    /**
     * Saves Gemini API key.
     */
    fun saveGeminiApiKey(apiKey: String) {
        geminiClassifier.saveApiKey(apiKey)
    }

    /**
     * Gets the category by ID from default categories.
     */
    fun getCategoryById(id: String): CategoryGridAdapter.Category? {
        return CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == id }
    }

    /**
     * Gets the uncategorized category for display.
     */
    fun getUncategorizedCategory(): CategoryGridAdapter.Category {
        return CategoryGridAdapter.Category(
            id = GeminiCategoryClassifier.UNCATEGORIZED_ID,
            name = GeminiCategoryClassifier.UNCATEGORIZED_NAME,
            emoji = "❓"
        )
    }

    /**
     * Releases resources.
     */
    fun close() {
        tfliteClassifier.close()
    }
}
