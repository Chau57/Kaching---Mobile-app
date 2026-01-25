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
        private const val GEMINI_API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent"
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

            val categories = buildCategoryList()
            val prompt = buildPrompt(text, categories)
            Log.d(TAG, "Calling Gemini API for: '$text'")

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
     * Builds the list of available categories for the prompt.
     */
    private fun buildCategoryList(): String {
        // Only include categorizable items (exclude uncategorized)
        return CategoryGridAdapter.DEFAULT_CATEGORIES
            .filter { it.id != UNCATEGORIZED_ID }
            .joinToString("\n") { cat ->
                "- ${cat.id}: ${cat.name}"
            }
    }

    /**
     * Gets valid category IDs for strict matching.
     */
    private fun getValidCategoryIds(): String {
        return CategoryGridAdapter.DEFAULT_CATEGORIES
            .filter { it.id != UNCATEGORIZED_ID }
            .joinToString(", ") { "\"${it.id}\"" }
    }

    /**
     * Builds the classification prompt for Gemini.
     */
    private fun buildPrompt(text: String, categories: String): String {
        val validIds = getValidCategoryIds()
        return """
You are a financial transaction categorizer for a Vietnamese expense tracking app.

AVAILABLE CATEGORIES (use EXACTLY these category_id values):
$categories

VALID category_id values: [$validIds]

Transaction text to classify: "$text"

RESPOND WITH ONLY THIS JSON FORMAT:
{
  "category_id": "<MUST be one of: $validIds>",
  "confidence": <number between 0.0 and 1.0>
}

CLASSIFICATION RULES:
- "ăn", "cơm", "phở", "bún", "cafe", "coffee", "trà", "nhà hàng", "quán" → category_id: "food"
- "grab", "taxi", "xe", "xăng", "uber", "gojek", "bus", "tàu" → category_id: "transport"  
- "shopee", "lazada", "tiki", "mua", "shop", "store" → category_id: "shopping"
- "điện", "nước", "internet", "wifi", "gas", "thuê nhà" → category_id: "bills"
- "game", "netflix", "youtube", "spotify", "phim", "karaoke" → category_id: "entertainment"
- "thuốc", "bệnh viện", "khám", "doctor", "pharmacy" → category_id: "health"
- "học", "sách", "course", "trường", "school" → category_id: "education"
- "du lịch", "hotel", "khách sạn", "vé máy bay", "tour" → category_id: "travel"
- "mỹ phẩm", "spa", "tóc", "nail", "làm đẹp" → category_id: "beauty"
- "quà", "gift", "sinh nhật", "anniversary" → category_id: "gifts"
- "thú cưng", "pet", "chó", "mèo" → category_id: "pets"
- "gia đình", "con", "bố mẹ", "family" → category_id: "family"
- If unclear, use category_id: "general"

Set confidence: 0.9 if very clear match, 0.7-0.8 if likely match, 0.5-0.6 if uncertain, below 0.5 if guessing.

IMPORTANT: category_id MUST be exactly one of the valid IDs listed above. No other values allowed.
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
     * Parses the Gemini API response.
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

            // Extract JSON from response (handle markdown code blocks)
            val jsonContent = extractJson(content)
            Log.d(TAG, "Extracted JSON: $jsonContent")

            val resultJson = JSONObject(jsonContent)

            val categoryId = resultJson.optString("category_id", "general")
            val categoryName = resultJson.optString("category_name", "General")
            val confidence = resultJson.optDouble("confidence", 0.5).toFloat()

            Log.d(TAG, "Parsed: categoryId=$categoryId, confidence=$confidence")

            // Find matching category with fuzzy matching
            val validCategory = findMatchingCategory(categoryId)
            Log.d(TAG, "Matched category: ${validCategory?.id ?: "none"}")

            return if (validCategory != null && validCategory.id != UNCATEGORIZED_ID) {
                ClassificationResult(
                    categoryId = validCategory.id,
                    categoryName = validCategory.name,
                    confidence = confidence.coerceIn(0f, 1f),
                    reasoning = null
                )
            } else {
                // Fallback to general if category not found
                Log.w(TAG, "Category '$categoryId' not matched, using general")
                val generalCat = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == "general" }
                ClassificationResult(
                    categoryId = generalCat?.id ?: "general",
                    categoryName = generalCat?.name ?: "General",
                    confidence = confidence.coerceIn(0f, 1f) * 0.5f, // Lower confidence
                    reasoning = null
                )
            }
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
            "other" to "general",
            "others" to "general",
            "misc" to "general",
            "miscellaneous" to "general"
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

