package com.chulo.kaching.logic

import android.content.Context
import android.util.Log
import com.chulo.kaching.BuildConfig
import com.chulo.kaching.adapters.CategoryGridAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Gemini AI Category Classifier.
 * Uses Google's Gemini API to classify transaction text into categories.
 */
class GeminiCategoryClassifier(private val context: Context) {

    companion object {
        private const val TAG = "GeminiClassifier"
        private const val GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1/models/gemini-2.0-flash:generateContent"
        const val CONFIDENCE_THRESHOLD = 0.7f
        const val UNCATEGORIZED_ID = "uncategorized"
        const val UNCATEGORIZED_NAME = "Chưa phân loại"
    }

    /**
     * Classification result from Gemini API.
     */
    data class ClassificationResult(
        val categoryId: String,
        val categoryName: String,
        val confidence: Float,
        val reasoning: String? = null
    ) {
        val isConfident: Boolean get() = confidence >= CONFIDENCE_THRESHOLD
    }

    /**
     * Classifies the transaction text using Gemini AI.
     *
     * @param text The transaction description/content to classify
     * @return ClassificationResult with category and confidence
     */
    suspend fun classifyTransaction(text: String): Result<ClassificationResult> = withContext(Dispatchers.IO) {
        try {
            val apiKey = getApiKey()
            Log.d(TAG, "API Key available: ${!apiKey.isNullOrBlank()}, length: ${apiKey?.length ?: 0}")

            if (apiKey.isNullOrBlank()) {
                Log.e(TAG, "API key is null or blank!")
                return@withContext Result.failure(Exception("Gemini API key not configured"))
            }

            val prompt = buildPrompt(text)
            Log.d(TAG, "Calling Gemini API for: '$text'")
            Log.d(TAG, "Using API Key: $apiKey")

            val response = callGeminiAPI(apiKey, prompt)
            Log.d(TAG, "Gemini API response received, length: ${response.length}")

            val result = parseResponse(response)

            Log.d(TAG, "Classification result: ${result.categoryId} (${result.confidence})")
            Result.success(result)
        } catch (e: Exception) {
            Log.e(TAG, "Classification failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Gets the API key from BuildConfig or SharedPreferences.
     */
    private fun getApiKey(): String? {
        // Try BuildConfig first (set via gradle buildConfigField)
        return try {
            val key = BuildConfig.GEMINI_API_KEY
            Log.d(TAG, "BuildConfig API key length: ${key.length}")
            if (key.isNotBlank()) key else getApiKeyFromPrefs()
        } catch (e: Exception) {
            Log.d(TAG, "BuildConfig not available, trying SharedPrefs")
            getApiKeyFromPrefs()
        }
    }

    private fun getApiKeyFromPrefs(): String? {
        return context.getSharedPreferences("kaching_prefs", Context.MODE_PRIVATE)
            .getString("gemini_api_key", null)
    }

    /**
     * Builds the classification prompt for Gemini.
     * Simplified: Single-word output, few-shot examples, no JSON.
     */
    private fun buildPrompt(text: String): String {
        return """
You are a transaction categorizer for a personal finance app. 
Classify the input into exactly ONE of the following category IDs.

IDs:
- Expense: supermarket, dining, transport, education, shopping, entertainment, beauty, health, charity, bills, housing, family, invest, study
- Income: salary, bonus, business, profit, subsidy, debt_collect

RULES:
- Output ONLY the category ID.
- If the input is about income/receiving money, use an income ID.
- If the input is vague or seemingly random text, output "undefined".
- If it clearly fits none of the above specific categories, output "undefined".
- Do NOT explain. Do NOT output punctuation.

EXAMPLES:
"grab to district 1" -> transport
"buy rice and meat" -> supermarket
"coffee with friends" -> dining
"tuition fee" -> education
"salary january" -> salary
"sell old clothes" -> business
"movie ticket" -> entertainment
"electricity bill" -> bills

INPUT: "$text"
OUTPUT:
""".trimIndent()
    }

    /**
     * Calls the Gemini API with the prompt.
     */
    private fun callGeminiAPI(apiKey: String, prompt: String): String {
        Log.d(TAG, "Making API call to Gemini...")
        val url = URL("$GEMINI_API_URL?key=$apiKey")
        val connection = url.openConnection() as HttpURLConnection

        try {
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 30000
            connection.readTimeout = 30000

            val requestBody = JSONObject().apply {
                put("contents", org.json.JSONArray().apply {
                    put(JSONObject().apply {
                        put("parts", org.json.JSONArray().apply {
                            put(JSONObject().apply {
                                put("text", prompt)
                            })
                        })
                    })
                })
                put("generationConfig", JSONObject().apply {
                    put("temperature", 0.3)
                    put("maxOutputTokens", 256)
                })
            }

            Log.d(TAG, "Request body length: ${requestBody.toString().length}")

            OutputStreamWriter(connection.outputStream).use { writer ->
                writer.write(requestBody.toString())
                writer.flush()
            }

            val responseCode = connection.responseCode
            Log.d(TAG, "API response code: $responseCode")

            if (responseCode != HttpURLConnection.HTTP_OK) {
                val errorStream = connection.errorStream
                val error = errorStream?.bufferedReader()?.readText() ?: "Unknown error"
                Log.e(TAG, "API error response: $error")
                throw Exception("API error $responseCode: $error")
            }

            val response = BufferedReader(InputStreamReader(connection.inputStream)).use { reader ->
                reader.readText()
            }
            Log.d(TAG, "API response received successfully, length: ${response.length}")
            return response
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Valid category IDs for direct matching.
     */
    private val VALID_CATEGORY_IDS = setOf(
        "supermarket", "dining", "transport", "education", "shopping", "entertainment", 
        "beauty", "health", "charity", "bills", "housing", "family", "invest", "study",
        "salary", "bonus", "business", "profit", "subsidy", "debt_collect",
        "undefined"
    )

    /**
     * Parses the Gemini API response.
     * Expects a single word output (category ID).
     */
    private fun parseResponse(response: String): ClassificationResult {
        try {
            Log.d(TAG, "Parsing response...")
            val json = JSONObject(response)
            val candidates = json.getJSONArray("candidates")

            if (candidates.length() == 0) {
                Log.e(TAG, "No candidates in response")
                return createUncategorizedResult("No candidates in response")
            }

            val content = candidates.getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
                .getJSONObject(0)
                .getString("text")

            Log.d(TAG, "Gemini text response: $content")

            // Parse single-word response
            val categoryId = content.trim().lowercase()
                .replace("\"", "")
                .replace(".", "")
                .replace(",", "")
                .split("\\s+".toRegex())
                .firstOrNull() ?: "general"

            Log.d(TAG, "Extracted categoryId: $categoryId")

            // Validate against known categories
            val finalCategoryId = if (categoryId in VALID_CATEGORY_IDS) categoryId else "general"
            val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == finalCategoryId }

            // Use fixed confidence - don't trust model's self-assessment
            val confidence = if (finalCategoryId == "general") 0.5f else 0.85f

            return ClassificationResult(
                categoryId = finalCategoryId,
                categoryName = category?.name ?: "General",
                confidence = confidence,
                reasoning = null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse response: $response", e)
            return createUncategorizedResult("Parse error: ${e.message}")
        }
    }

    /**
     * Finds matching category with fuzzy matching for variations.
     */
    private fun findMatchingCategory(categoryId: String): CategoryGridAdapter.Category? {
        val normalizedId = categoryId.lowercase().trim()

        // Direct match
        CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == normalizedId }?.let { return it }

        // Fuzzy matching map for common variations
        val fuzzyMap = mapOf(
            "food_dining" to "food",
            "food_and_dining" to "food",
            "food & dining" to "food",
            "dining" to "food",
            "restaurant" to "food",
            "transportation" to "transport",
            "transportation" to "transport",
            "bills_utilities" to "bills",
            "bills_and_utilities" to "bills",
            "utilities" to "bills",
            "healthcare" to "health",
            "medical" to "health",
            "learning" to "education",
            "study" to "education",
            "cosmetics" to "beauty",
            "personal_care" to "beauty",
            "presents" to "gifts",
            "gift" to "gifts",
            "animals" to "pets",
            "pet" to "pets",
            "other" to "undefined",
            "others" to "undefined",
            "misc" to "undefined",
            "miscellaneous" to "undefined",
            "general" to "undefined"
        )

        fuzzyMap[normalizedId]?.let { mappedId ->
            return CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == mappedId }
        }

        // Partial match - check if category ID contains any valid ID
        for (cat in CategoryGridAdapter.DEFAULT_CATEGORIES) {
            if (normalizedId.contains(cat.id) || cat.id.contains(normalizedId)) {
                return cat
            }
        }

        return null
    }

    /**
     * Extracts JSON from response text (handles markdown code blocks).
     */
    private fun extractJson(text: String): String {
        // Remove markdown code block if present
        val cleaned = text.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        // Find JSON object
        val startIndex = cleaned.indexOf('{')
        val endIndex = cleaned.lastIndexOf('}')

        return if (startIndex >= 0 && endIndex > startIndex) {
            cleaned.substring(startIndex, endIndex + 1)
        } else {
            cleaned
        }
    }

    /**
     * Creates an uncategorized result for error cases.
     */
    private fun createUncategorizedResult(reason: String): ClassificationResult {
        return ClassificationResult(
            categoryId = UNCATEGORIZED_ID,
            categoryName = UNCATEGORIZED_NAME,
            confidence = 0f,
            reasoning = reason
        )
    }

    /**
     * Checks if the API key is configured.
     */
    fun isApiKeyConfigured(): Boolean {
        val key = getApiKey()
        val configured = !key.isNullOrBlank()
        Log.d(TAG, "isApiKeyConfigured: $configured (key length: ${key?.length ?: 0})")
        return configured
    }

    /**
     * Saves the API key to SharedPreferences.
     */
    fun saveApiKey(apiKey: String) {
        context.getSharedPreferences("kaching_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("gemini_api_key", apiKey)
            .apply()
    }
}

