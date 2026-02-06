package com.chulo.kaching.logic

import android.content.Context
import android.util.Log
import com.chulo.kaching.data.CategoryLabel
import com.chulo.kaching.data.CategoryLabelDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Handles training data preparation and model training for category classification.
 *
 * ## ML Architecture for Transaction Category Classification
 *
 * ### Model Architecture: Lightweight Text Classifier
 *
 * We use a TensorFlow Lite compatible architecture optimized for on-device inference:
 *
 * ```
 * Input: Transaction text (max 64 tokens)
 *    ↓
 * Embedding Layer (vocab_size × 32 dimensions)
 *    ↓
 * Global Average Pooling 1D
 *    ↓
 * Dense Layer (64 units, ReLU activation)
 *    ↓
 * Dropout (0.3)
 *    ↓
 * Dense Layer (32 units, ReLU activation)
 *    ↓
 * Output Layer (num_categories, Softmax activation)
 * ```
 *
 * ### Why This Architecture?
 *
 * 1. **Embedding + Global Average Pooling**: Handles variable-length text efficiently
 *    without complex RNN/Transformer overhead. Works well for short transaction descriptions.
 *
 * 2. **Small Embedding Dimension (32)**: Sufficient for Vietnamese/English transaction text.
 *    Keeps model size under 500KB for fast loading.
 *
 * 3. **Two Dense Layers**: Provides enough capacity to learn category patterns while
 *    remaining fast on mobile devices (~5ms inference time).
 *
 * 4. **Dropout**: Prevents overfitting on small training sets (especially important
 *    when starting with limited user data).
 *
 * ### Training Strategy
 *
 * 1. **Data Sources**:
 *    - User's own labeled transactions (highest priority)
 *    - User corrections (valuable for improving accuracy)
 *    - Global training labels (crowd-sourced, lower weight)
 *
 * 2. **Class Balancing**:
 *    - Oversample minority classes
 *    - Undersample majority classes to max 50 samples
 *    - Ensures model doesn't always predict "Food & Dining"
 *
 * 3. **Transfer Learning**:
 *    - Pre-trained vocabulary from global data
 *    - Fine-tune on user's local data
 *    - Personalization without losing general knowledge
 *
 * 4. **Continuous Learning**:
 *    - Monitor correction rate
 *    - Retrain when accuracy drops below threshold
 *    - Periodic refresh every 100 new labeled samples
 */
class CategoryModelTrainer(
    private val context: Context,
    private val labelDao: CategoryLabelDao
) {
    companion object {
        private const val TAG = "CategoryModelTrainer"

        // Model parameters
        const val MAX_SEQUENCE_LENGTH = 64
        const val EMBEDDING_DIM = 32
        const val HIDDEN_UNITS_1 = 64
        const val HIDDEN_UNITS_2 = 32
        const val DROPOUT_RATE = 0.3f

        // Training parameters
        const val MIN_SAMPLES = 50
        const val MIN_SAMPLES_PER_CATEGORY = 3
        const val MAX_SAMPLES_PER_CATEGORY = 50
        const val MIN_CATEGORIES = 3

        // Files
        private const val TRAINING_DATA_FILE = "training_data.json"
        private const val VOCABULARY_FILE = "category_vocab.txt"
        private const val MODEL_CONFIG_FILE = "model_config.json"
        private const val DATA_HASH_FILE = "training_data_hash.txt"
    }

    /**
     * Training data statistics.
     */
    data class TrainingStats(
        val totalSamples: Int,
        val localSamples: Int,
        val globalSamples: Int,
        val categories: Int,
        val vocabularySize: Int,
        val isReadyForTraining: Boolean,
        val missingRequirements: List<String>
    )

    /**
     * Prepared training data ready for model training.
     */
    data class PreparedTrainingData(
        val samples: List<TrainingSample>,
        val vocabulary: Map<String, Int>,
        val categoryIndex: Map<String, Int>,
        val stats: TrainingStats
    )

    /**
     * Single training sample.
     */
    data class TrainingSample(
        val text: String,
        val categoryId: String,
        val categoryName: String,
        val source: String,
        val weight: Float = 1.0f
    )

    /**
     * Prepares training data from local and global labels.
     */
    suspend fun prepareTrainingData(): PreparedTrainingData = withContext(Dispatchers.IO) {
        Log.d(TAG, "Preparing training data...")

        val allLabels = labelDao.getConfirmedLabelsSync()

        // Separate local vs global data
        val localLabels = allLabels.filter {
            it.userId != "system" && it.labelSource != "global_import"
        }
        val globalLabels = allLabels.filter {
            it.userId == "system" || it.labelSource == "global_import"
        }

        Log.d(TAG, "Found ${localLabels.size} local labels, ${globalLabels.size} global labels")

        // Filter for quality
        val qualityLocalLabels = localLabels.filter { isHighQuality(it) }
        val qualityGlobalLabels = globalLabels.filter { isHighQuality(it) }

        // Convert to training samples with different weights
        val localSamples = qualityLocalLabels.map { label ->
            TrainingSample(
                text = label.inputText.trim().lowercase(),
                categoryId = label.categoryId,
                categoryName = label.categoryName,
                source = label.labelSource,
                weight = getWeightForSource(label.labelSource, isLocal = true)
            )
        }

        val globalSamples = qualityGlobalLabels.map { label ->
            TrainingSample(
                text = label.inputText.trim().lowercase(),
                categoryId = label.categoryId,
                categoryName = label.categoryName,
                source = "global",
                weight = 0.5f // Lower weight for global data
            )
        }

        // Combine and balance
        val allSamples = localSamples + globalSamples
        val balancedSamples = balanceClasses(allSamples)

        // Build vocabulary
        val vocabulary = buildVocabulary(balancedSamples.map { it.text })

        // Build category index
        val categoryIndex = balancedSamples
            .map { it.categoryId }
            .distinct()
            .sorted()
            .mapIndexed { index, categoryId -> categoryId to index }
            .toMap()

        // Check requirements
        val missingRequirements = mutableListOf<String>()
        if (balancedSamples.size < MIN_SAMPLES) {
            missingRequirements.add("Need at least $MIN_SAMPLES samples (have ${balancedSamples.size})")
        }
        if (categoryIndex.size < MIN_CATEGORIES) {
            missingRequirements.add("Need at least $MIN_CATEGORIES categories (have ${categoryIndex.size})")
        }

        val stats = TrainingStats(
            totalSamples = balancedSamples.size,
            localSamples = localSamples.size,
            globalSamples = globalSamples.size,
            categories = categoryIndex.size,
            vocabularySize = vocabulary.size,
            isReadyForTraining = missingRequirements.isEmpty(),
            missingRequirements = missingRequirements
        )

        Log.d(TAG, "Prepared training data: $stats")

        PreparedTrainingData(
            samples = balancedSamples,
            vocabulary = vocabulary,
            categoryIndex = categoryIndex,
            stats = stats
        )
    }

    /**
     * Checks if a label is high quality for training.
     */
    private fun isHighQuality(label: CategoryLabel): Boolean {
        // Must be confirmed
        if (!label.userConfirmed) return false

        // Text must be meaningful
        val text = label.inputText.trim()
        if (text.length < 3 || text.length > 100) return false

        // Must have valid category
        if (label.categoryId.isBlank()) return false

        // Skip very generic texts
        val genericTexts = setOf("test", "abc", "123", "asdf")
        if (text.lowercase() in genericTexts) return false

        return true
    }

    /**
     * Gets weight for a training sample based on its source.
     * Higher weight = more influence during training.
     */
    private fun getWeightForSource(source: String, isLocal: Boolean): Float {
        return when {
            source == "user_correction" -> 2.0f  // Corrections are very valuable
            source == "manual" && isLocal -> 1.5f  // Manual selections are trusted
            source == "gemini" -> 1.0f  // Gemini predictions are baseline
            else -> 0.8f
        }
    }

    /**
     * Balances classes by oversampling minority and undersampling majority.
     */
    private fun balanceClasses(samples: List<TrainingSample>): List<TrainingSample> {
        val grouped = samples.groupBy { it.categoryId }

        if (grouped.isEmpty()) return emptyList()

        // Calculate target count (median between min and max)
        val counts = grouped.values.map { it.size }
        val targetCount = (counts.average().toInt())
            .coerceIn(MIN_SAMPLES_PER_CATEGORY, MAX_SAMPLES_PER_CATEGORY)

        return grouped.flatMap { (_, categoryItems) ->
            when {
                categoryItems.size < targetCount -> {
                    // Oversample: repeat items with slight variation
                    val result = mutableListOf<TrainingSample>()
                    var index = 0
                    repeat(targetCount) {
                        result.add(categoryItems[index % categoryItems.size])
                        index++
                    }
                    result
                }
                categoryItems.size > targetCount -> {
                    // Undersample: keep most recent and high-weight items
                    categoryItems
                        .sortedByDescending { it.weight }
                        .take(targetCount)
                }
                else -> categoryItems
            }
        }
    }

    /**
     * Builds vocabulary from training texts.
     */
    private fun buildVocabulary(texts: List<String>): Map<String, Int> {
        val wordFrequency = mutableMapOf<String, Int>()

        texts.forEach { text ->
            tokenize(text).forEach { word ->
                wordFrequency[word] = wordFrequency.getOrDefault(word, 0) + 1
            }
        }

        // Keep words that appear at least twice, up to 5000 words
        val vocabulary = wordFrequency
            .filter { it.value >= 2 }
            .entries
            .sortedByDescending { it.value }
            .take(5000)
            .mapIndexed { index, entry -> entry.key to (index + 1) } // 0 reserved for unknown
            .toMap()

        Log.d(TAG, "Built vocabulary with ${vocabulary.size} words")
        return vocabulary
    }

    /**
     * Simple tokenizer for Vietnamese/English text.
     */
    private fun tokenize(text: String): List<String> {
        return text
            .lowercase()
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it.length >= 2 }
    }

    /**
     * Saves training data to files for external training pipeline.
     */
    suspend fun exportTrainingData(): File = withContext(Dispatchers.IO) {
        val preparedData = prepareTrainingData()

        // Save training data JSON
        val dataFile = File(context.filesDir, TRAINING_DATA_FILE)
        val jsonArray = JSONArray()

        preparedData.samples.forEach { sample ->
            val jsonObj = JSONObject().apply {
                put("text", sample.text)
                put("category_id", sample.categoryId)
                put("category_name", sample.categoryName)
                put("source", sample.source)
                put("weight", sample.weight)
            }
            jsonArray.put(jsonObj)
        }
        dataFile.writeText(jsonArray.toString(2))

        // Save vocabulary
        val vocabFile = File(context.filesDir, VOCABULARY_FILE)
        val vocabLines = preparedData.vocabulary.entries
            .sortedBy { it.value }
            .joinToString("\n") { it.key }
        vocabFile.writeText(vocabLines)

        // Save model config
        val configFile = File(context.filesDir, MODEL_CONFIG_FILE)
        val config = JSONObject().apply {
            put("max_sequence_length", MAX_SEQUENCE_LENGTH)
            put("embedding_dim", EMBEDDING_DIM)
            put("hidden_units_1", HIDDEN_UNITS_1)
            put("hidden_units_2", HIDDEN_UNITS_2)
            put("dropout_rate", DROPOUT_RATE)
            put("vocabulary_size", preparedData.vocabulary.size + 1) // +1 for unknown
            put("num_categories", preparedData.categoryIndex.size)
            put("categories", JSONArray(preparedData.categoryIndex.keys.toList()))
        }
        configFile.writeText(config.toString(2))

        // Save data hash for change detection
        val hash = computeDataHash(preparedData.samples)
        File(context.filesDir, DATA_HASH_FILE).writeText(hash)

        Log.d(TAG, "Exported training data to ${dataFile.absolutePath}")
        dataFile
    }

    /**
     * Checks if training data has changed since last export.
     */
    suspend fun hasTrainingDataChanged(): Boolean = withContext(Dispatchers.IO) {
        val hashFile = File(context.filesDir, DATA_HASH_FILE)
        if (!hashFile.exists()) return@withContext true

        val preparedData = prepareTrainingData()
        val currentHash = computeDataHash(preparedData.samples)
        val savedHash = hashFile.readText()

        currentHash != savedHash
    }

    /**
     * Computes a hash of training data for change detection.
     */
    private fun computeDataHash(samples: List<TrainingSample>): String {
        val content = samples
            .sortedBy { it.text }
            .joinToString("|") { "${it.text}:${it.categoryId}" }

        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(content.toByteArray())
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Gets the current training status.
     */
    suspend fun getTrainingStatus(): TrainingStats {
        val preparedData = prepareTrainingData()
        return preparedData.stats
    }
}

