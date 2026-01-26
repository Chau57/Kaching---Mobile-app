package com.chulo.kaching.logic

import android.graphics.Bitmap
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionSource
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * OCR Engine using Google ML Kit for receipt scanning.
 * Extracts transaction amount and details from receipt images.
 */
object OCREngine {
    
    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    
    // Amount patterns for receipts
    private val AMOUNT_PATTERNS = listOf(
        """(?:Total|Tổng|Thành tiền|Amount|Subtotal):?\s*([\d,.]+)\s*(?:VND|đ|dong)?""".toRegex(RegexOption.IGNORE_CASE),
        """(?:VND|đ)\s*([\d,.]+)""".toRegex(RegexOption.IGNORE_CASE),
        """([\d,.]+)\s*(?:VND|đ|dong|đồng)""".toRegex(RegexOption.IGNORE_CASE),
        """\$\s*([\d,.]+)""".toRegex(),
        """([\d]{1,3}(?:[.,]\d{3})+)""".toRegex() // Large formatted numbers
    )
    
    // Merchant/store name patterns
    private val MERCHANT_PATTERNS = listOf(
        """(?:Store|Shop|Restaurant|Cửa hàng|Nhà hàng):?\s*(.+)""".toRegex(RegexOption.IGNORE_CASE),
        """^([A-Z][A-Za-z\s&]+)$""".toRegex(RegexOption.MULTILINE) // Capitalized names at start
    )
    
    /**
     * Process receipt image and extract transaction.
     * 
     * @param bitmap The receipt image
     * @return Transaction if extraction successful, null otherwise
     */
    /**
     * Process receipt image and extract transaction.
     * 
     * @param bitmap The receipt image
     * @param classifier AI classifier manager
     * @return Transaction if extraction successful, null otherwise
     */
    suspend fun processReceiptImage(
        bitmap: Bitmap,
        classifier: com.chulo.kaching.logic.CategoryClassifierManager
    ): Transaction? {
        val extractedText = recognizeText(bitmap)
        if (extractedText.isBlank()) return null
        
        val amount = extractAmount(extractedText)
        if (amount == null || amount == 0L) return null
        
        val content = extractMerchant(extractedText) ?: "Receipt Scan"
        
        // Use AI classification (Offline/TFLite priority)
        val classification = classifier.classifyTransaction(
            text = "$content $extractedText", // Context helps
            preferOnline = false,
            allowGemini = true // Apps usually have internet, receipts trigger manually
        )
        
        return Transaction(
            amount = amount,
            content = content,
            category = classification.categoryName,
            source = TransactionSource.OCR,
            rawBody = extractedText,
            isExpense = true
        )
    }
    
    /**
     * Recognize text from bitmap using ML Kit.
     */
    private suspend fun recognizeText(bitmap: Bitmap): String {
        return suspendCancellableCoroutine { continuation ->
            val image = InputImage.fromBitmap(bitmap, 0)
            
            textRecognizer.process(image)
                .addOnSuccessListener { visionText ->
                    continuation.resume(visionText.text)
                }
                .addOnFailureListener { e ->
                    continuation.resumeWithException(e)
                }
        }
    }
    
    /**
     * Extract the total amount from OCR text.
     * Prioritizes "Total" or "Thành tiền" labeled amounts.
     */
    private fun extractAmount(text: String): Long? {
        val amounts = mutableListOf<Pair<Long, Int>>() // amount to priority
        
        for ((index, pattern) in AMOUNT_PATTERNS.withIndex()) {
            pattern.findAll(text).forEach { match ->
                val amountStr = match.groupValues.getOrNull(1) ?: match.value
                parseAmountString(amountStr)?.let { amount ->
                    amounts.add(amount to index)
                }
            }
        }
        
        // Return highest priority (lowest index) and highest amount
        return amounts
            .sortedWith(compareBy({ it.second }, { -it.first }))
            .firstOrNull()?.first
    }
    
    /**
     * Parse amount string to Long.
     */
    private fun parseAmountString(amountStr: String): Long? {
        return try {
            val cleaned = amountStr
                .replace(",", "")
                .replace(".", "")
                .replace(" ", "")
                .filter { it.isDigit() }
            cleaned.toLongOrNull()
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Extract merchant name from OCR text.
     */
    private fun extractMerchant(text: String): String? {
        for (pattern in MERCHANT_PATTERNS) {
            pattern.find(text)?.let { match ->
                val merchant = match.groupValues.getOrNull(1)?.trim()
                if (!merchant.isNullOrBlank() && merchant.length in 2..50) {
                    return merchant
                }
            }
        }
        
        // Fallback: use first non-empty line as merchant
        val firstLine = text.lines()
            .firstOrNull { it.trim().length in 3..50 && !it.contains(Regex("""\d{6,}""")) }
        
        return firstLine?.trim()
    }
    
    /**
     * Close the text recognizer when no longer needed.
     */
    fun close() {
        textRecognizer.close()
    }
    
    // Helper extension to access ParsingEngine's private method
    private fun ParsingEngine.detectCategory(text: String): String {
        val lowerText = text.lowercase()
        
        val categories = mapOf(
            "Food & Dining" to listOf("cafe", "coffee", "restaurant", "food", "ăn", "drink"),
            "Shopping" to listOf("store", "shop", "mart", "retail"),
            "Transport" to listOf("gas", "petrol", "parking"),
            "Entertainment" to listOf("cinema", "movie", "game"),
            "Bills & Utilities" to listOf("electric", "water", "internet")
        )
        
        for ((category, keywords) in categories) {
            if (keywords.any { lowerText.contains(it) }) {
                return category
            }
        }
        
        return "General"
    }
}
