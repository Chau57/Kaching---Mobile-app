package com.chulo.kaching.logic

import android.content.Context
import android.util.Log
import com.chulo.kaching.adapters.CategoryGridAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.MappedByteBuffer
import java.nio.channels.FileChannel

/**
 * TensorFlow Lite Category Classifier for on-device inference.
 * Provides fast, offline category classification after training with collected labels.
 */
class TFLiteCategoryClassifier(private val context: Context) {

    companion object {
        private const val TAG = "TFLiteClassifier"
        private const val MODEL_FILE = "category_classifier.tflite"
        private const val VOCAB_FILE = "category_vocab.txt"
        private const val MAX_SEQUENCE_LENGTH = 64
        const val CONFIDENCE_THRESHOLD = 0.75f

        // Minimum training samples required
        const val MIN_TRAINING_SAMPLES = 50
        const val MIN_SAMPLES_PER_CATEGORY = 3
    }

    private var interpreter: Interpreter? = null
    private var vocabulary: Map<String, Int> = emptyMap()
    private var categoryIndex: List<String> = emptyList()
    private var isModelLoaded = false

    /**
     * Classification result from TFLite model.
     */
    data class ClassificationResult(
        val categoryId: String,
        val categoryName: String,
        val confidence: Float,
        val allPredictions: Map<String, Float> = emptyMap()
    ) {
        val isConfident: Boolean get() = confidence >= CONFIDENCE_THRESHOLD
    }

    /**
     * Initializes the classifier by loading the model and vocabulary.
     */
    suspend fun initialize(): Boolean = withContext(Dispatchers.IO) {
        try {
            val modelFile = File(context.filesDir, MODEL_FILE)
            val vocabFile = File(context.filesDir, VOCAB_FILE)

            if (!modelFile.exists() || !vocabFile.exists()) {
                Log.d(TAG, "Model or vocabulary file not found. Need training first.")
                return@withContext false
            }

            // Load vocabulary
            vocabulary = loadVocabulary(vocabFile)

            // Load category index
            categoryIndex = CategoryGridAdapter.DEFAULT_CATEGORIES.map { it.id }

            // Load TFLite model
            val modelBuffer = loadModelFile(modelFile)
            interpreter = Interpreter(modelBuffer)

            isModelLoaded = true
            Log.d(TAG, "TFLite model loaded successfully")
            true
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize TFLite classifier", e)
            isModelLoaded = false
            false
        }
    }

    /**
     * Classifies the transaction text using the on-device model.
     */
    suspend fun classifyTransaction(text: String): Result<ClassificationResult> = withContext(Dispatchers.IO) {
        try {
            if (!isModelLoaded || interpreter == null) {
                return@withContext Result.failure(Exception("Model not loaded"))
            }

            // Preprocess text
            val inputBuffer = preprocessText(text)

            // Run inference
            val outputBuffer = Array(1) { FloatArray(categoryIndex.size) }
            interpreter?.run(inputBuffer, outputBuffer)

            // Find best prediction
            val predictions = outputBuffer[0]
            var maxIndex = 0
            var maxConfidence = predictions[0]

            for (i in predictions.indices) {
                if (predictions[i] > maxConfidence) {
                    maxConfidence = predictions[i]
                    maxIndex = i
                }
            }

            val categoryId = categoryIndex.getOrElse(maxIndex) { "general" }
            val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == categoryId }

            // Build all predictions map
            val allPredictions = categoryIndex.mapIndexed { index, catId ->
                catId to predictions.getOrElse(index) { 0f }
            }.toMap()

            Result.success(ClassificationResult(
                categoryId = categoryId,
                categoryName = category?.name ?: "General",
                confidence = maxConfidence.coerceIn(0f, 1f),
                allPredictions = allPredictions
            ))
        } catch (e: Exception) {
            Log.e(TAG, "Classification failed", e)
            Result.failure(e)
        }
    }

    /**
     * Preprocesses text for model input.
     * Tokenizes and pads/truncates to MAX_SEQUENCE_LENGTH.
     */
    private fun preprocessText(text: String): ByteBuffer {
        val tokens = tokenize(text.lowercase())
        val indices = tokens.map { vocabulary[it] ?: 0 } // 0 for unknown

        // Pad or truncate
        val paddedIndices = when {
            indices.size >= MAX_SEQUENCE_LENGTH -> indices.take(MAX_SEQUENCE_LENGTH)
            else -> indices + List(MAX_SEQUENCE_LENGTH - indices.size) { 0 }
        }

        // Create input buffer
        val inputBuffer = ByteBuffer.allocateDirect(MAX_SEQUENCE_LENGTH * 4)
        inputBuffer.order(ByteOrder.nativeOrder())
        paddedIndices.forEach { inputBuffer.putFloat(it.toFloat()) }
        inputBuffer.rewind()

        return inputBuffer
    }

    /**
     * Simple tokenizer for Vietnamese/English text.
     */
    private fun tokenize(text: String): List<String> {
        return text
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
    }

    /**
     * Loads vocabulary from file.
     */
    private fun loadVocabulary(file: File): Map<String, Int> {
        return file.readLines()
            .mapIndexed { index, word -> word to index }
            .toMap()
    }

    /**
     * Loads TFLite model file into memory.
     */
    private fun loadModelFile(file: File): MappedByteBuffer {
        val inputStream = FileInputStream(file)
        val channel = inputStream.channel
        return channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size())
    }

    /**
     * Checks if the model is loaded and ready for inference.
     */
    fun isReady(): Boolean = isModelLoaded

    /**
     * Checks if enough training data is available.
     */
    suspend fun hasEnoughTrainingData(labelDao: com.chulo.kaching.data.CategoryLabelDao): Boolean {
        val count = labelDao.getConfirmedLabelCount()
        return count >= MIN_TRAINING_SAMPLES
    }

    /**
     * Releases model resources.
     */
    fun close() {
        interpreter?.close()
        interpreter = null
        isModelLoaded = false
    }

    /**
     * Gets the model file for external training pipeline.
     */
    fun getModelPath(): String = File(context.filesDir, MODEL_FILE).absolutePath

    /**
     * Gets the vocabulary file path.
     */
    fun getVocabPath(): String = File(context.filesDir, VOCAB_FILE).absolutePath
}

