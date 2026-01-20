package com.chulo.kaching.logic

import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionSource

/**
 * Voice input processor.
 * Extracts transaction data from speech-to-text results.
 */
object VoiceProcessor {
    
    // Number extraction pattern (supports Vietnamese and English)
    private val NUMBER_PATTERN = """(\d+(?:[.,]\d+)?)\s*(?:k|K|nghìn|ngàn|tr|triệu|đ|dong|VND|dollars?|\$)?""".toRegex()
    
    // Multiplier keywords
    private val MULTIPLIERS = mapOf(
        "k" to 1000L,
        "K" to 1000L,
        "nghìn" to 1000L,
        "ngàn" to 1000L,
        "tr" to 1000000L,
        "triệu" to 1000000L
    )
    
    // Category keywords for voice input
    private val VOICE_CATEGORY_KEYWORDS = mapOf(
        "Food & Dining" to listOf(
            "ăn", "food", "cafe", "coffee", "cà phê", "trà", "tea", 
            "breakfast", "lunch", "dinner", "sáng", "trưa", "tối",
            "bánh mì", "phở", "bún", "cơm", "rice"
        ),
        "Transport" to listOf(
            "grab", "taxi", "xe", "car", "bus", "xăng", "gas", "petrol",
            "uber", "gojek", "be", "đi lại", "transport"
        ),
        "Shopping" to listOf(
            "mua", "buy", "shopping", "shop", "store", "cửa hàng"
        ),
        "Entertainment" to listOf(
            "phim", "movie", "game", "music", "nhạc", "karaoke"
        ),
        "Bills & Utilities" to listOf(
            "điện", "electric", "nước", "water", "internet", "bill", "hóa đơn"
        )
    )
    
    /**
     * Process voice transcription to extract transaction.
     * 
     * Example inputs:
     * - "Bánh mì 20k"
     * - "Coffee 5 dollars at Starbucks"
     * - "Paid gas 45.00 via credit card"
     * - "Grab 50 nghìn"
     * 
     * @param transcription The text from speech recognition
     * @return Transaction if parsing successful, null otherwise
     */
    fun processVoiceInput(transcription: String): Transaction? {
        val amount = extractAmount(transcription)
        if (amount == null || amount == 0L) return null
        
        val category = detectCategory(transcription)
        val content = cleanContent(transcription)
        
        return Transaction(
            amount = amount,
            content = content,
            category = category,
            source = TransactionSource.VOICE,
            rawBody = transcription,
            isExpense = true // Voice input typically for expenses
        )
    }
    
    /**
     * Extract amount from voice transcription.
     */
    private fun extractAmount(text: String): Long? {
        val lowerText = text.lowercase()
        
        val match = NUMBER_PATTERN.find(lowerText) ?: return null
        val numberStr = match.groupValues[1].replace(",", ".").replace(".", "")
        
        var amount = numberStr.toLongOrNull() ?: return null
        
        // Check for multipliers
        val afterNumber = lowerText.substring(match.range.last + 1).trim()
        for ((keyword, multiplier) in MULTIPLIERS) {
            if (afterNumber.startsWith(keyword.lowercase())) {
                amount *= multiplier
                break
            }
        }
        
        // Also check within the match itself
        val fullMatch = match.value.lowercase()
        for ((keyword, multiplier) in MULTIPLIERS) {
            if (fullMatch.contains(keyword.lowercase()) && !fullMatch.endsWith(keyword.lowercase())) {
                continue
            }
            if (fullMatch.endsWith(keyword.lowercase())) {
                amount *= multiplier
                break
            }
        }
        
        return amount
    }
    
    /**
     * Detect category from voice input.
     */
    private fun detectCategory(text: String): String {
        val lowerText = text.lowercase()
        
        for ((category, keywords) in VOICE_CATEGORY_KEYWORDS) {
            if (keywords.any { lowerText.contains(it.lowercase()) }) {
                return category
            }
        }
        
        return "General"
    }
    
    /**
     * Clean and format the transcription as content.
     */
    private fun cleanContent(text: String): String {
        // Remove amount and common filler words
        var cleaned = text
            .replace(NUMBER_PATTERN, "")
            .replace("""(?i)\b(k|nghìn|ngàn|tr|triệu|đ|dong|vnd|dollars?)\b""".toRegex(), "")
            .replace("""(?i)\b(paid|for|at|via|using)\b""".toRegex(), "")
            .trim()
        
        // Capitalize first letter
        if (cleaned.isNotEmpty()) {
            cleaned = cleaned.replaceFirstChar { it.uppercase() }
        }
        
        return cleaned.ifEmpty { "Voice Entry" }
    }
}
