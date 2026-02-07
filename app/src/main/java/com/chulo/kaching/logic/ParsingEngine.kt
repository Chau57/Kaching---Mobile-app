package com.chulo.kaching.logic

import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionSource

/**
 * Parsing engine for extracting transaction data from SMS and notifications.
 * Supports VCB, Momo, Techcombank, and other common Vietnamese banks.
 */
object ParsingEngine {
    
    // ==================== REGEX PATTERNS ====================
    
    // VCB (Vietcombank) SMS patterns
    private val VCB_PATTERN = """SD TK .* ([-+]?) ?([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    private val VCB_PATTERN_2 = """(?:GD|Giao dich):? ?([-+])?([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    
    // Momo notification patterns
    private val MOMO_PATTERN = """(?:Bạn đã )?(thanh toán|chuyển|nhận) ([\d,.]+) ?đ""".toRegex(RegexOption.IGNORE_CASE)
    private val MOMO_MERCHANT_PATTERN = """cho (.+?)(?:\.|$)""".toRegex()
    
    // Techcombank patterns
    private val TCB_PATTERN = """Giao dich ([-+]?)([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    private val TCB_PATTERN_2 = """(?:PS|Phat sinh):? ?([-+])?([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    
    // MB Bank patterns
    private val MB_PATTERN = """(?:TK|Tai khoan) .* ([-+]?)([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    
    // BIDV patterns
    private val BIDV_PATTERN = """(?:GD|Giao dich):? ?([-+])?([\d,.]+) ?VND""".toRegex(RegexOption.IGNORE_CASE)
    
    // VietinBank (iPay) patterns
    // Format: "Giao dịch: -6,000VND" or "Giao dich: +100,000VND"
    private val VIETINBANK_PATTERN = """Giao d[ịi]ch:?\s*([-+]?)([\d,.]+)\s*VND""".toRegex(RegexOption.IGNORE_CASE)
    // Extract content: "Nội dung: ...text...; tai iPay"
    private val VIETINBANK_CONTENT_PATTERN = """N[ộo]i dung:?\s*(.+?)(?:;|$)""".toRegex(RegexOption.IGNORE_CASE)
    // Extract account: "Tài khoản: 1038***"
    private val VIETINBANK_ACCOUNT_PATTERN = """T[àa]i kho[aả]n:?\s*(\d+\**)""".toRegex(RegexOption.IGNORE_CASE)

    // Generic amount pattern (fallback)
    private val GENERIC_AMOUNT_PATTERN = """([\d,.]+) ?(?:VND|đ|dong|đồng)""".toRegex(RegexOption.IGNORE_CASE)
    
    // ==================== BANK PACKAGE NAMES ====================
    
    private val BANKING_PACKAGES = mapOf(
        "com.VCB" to "Vietcombank",
        "com.vn.momo" to "Momo",
        "vn.com.techcombank.bb.app" to "Techcombank",
        "com.mbmobile" to "MB Bank",
        "com.vnpay.bidv" to "BIDV",
        "com.tpb.mb.gprsandroid" to "TPBank",
        "vn.com.vib.myvib" to "VIB",
        "com.acb.acbmobile" to "ACB",
        "com.vietinbank.ipay" to "VietinBank",
        "vn.com.vietinbank.ipay" to "VietinBank",
        "com.vnpay.vietinbank" to "VietinBank",
        "com.shopee.vn" to "Shopee",
        "vn.com.vng.zalopay" to "ZaloPay",
        "com.viettel.viettelpay" to "Viettel Money"
    )
    
    // ==================== CATEGORY KEYWORDS ====================
    
    private val CATEGORY_KEYWORDS = mapOf(
        "Food & Dining" to listOf(
            "ăn", "cafe", "coffee", "trà", "tea", "bún", "phở", "cơm", "bánh",
            "restaurant", "nhà hàng", "quán", "grab food", "shopee food", "baemin",
            "starbucks", "highlands", "the coffee house", "gong cha", "kfc", "lotteria",
            "pizza", "burger", "sushi", "buffet", "beer", "bia"
        ),
        "Transport" to listOf(
            "grab", "uber", "gojek", "be", "taxi", "xe", "xăng", "petrol", "gas",
            "parking", "đỗ xe", "toll", "phí đường", "bus", "metro"
        ),
        "Shopping" to listOf(
            "shopee", "lazada", "tiki", "sendo", "thegioididong", "fpt shop",
            "cellphones", "điện máy", "vincom", "aeon", "lotte", "big c", "coopmart",
            "minimart", "circle k", "7-eleven", "gs25", "bach hoa xanh"
        ),
        "Entertainment" to listOf(
            "cgv", "lotte cinema", "galaxy", "bhd", "netflix", "spotify", "youtube",
            "game", "karaoke", "gym", "fitness", "spa", "massage"
        ),
        "Bills & Utilities" to listOf(
            "điện", "electric", "nước", "water", "internet", "wifi", "fpt", "vnpt",
            "viettel", "mobifone", "vinaphone", "bảo hiểm", "insurance", "thuế", "tax"
        )
    )
    
    // ==================== PARSING METHODS ====================
    
    /**
     * Parse SMS text to extract transaction data.
     * 
     * @param smsBody The raw SMS text
     * @param sender The SMS sender address
     * @return Transaction if parsing successful, null otherwise
     */
    fun parseSMS(smsBody: String, _sender: String): Transaction? {
        val amount = extractAmount(smsBody)
        if (amount == null || amount == 0L) return null
        
        val isExpense = detectIfExpense(smsBody)
        val category = detectCategory(smsBody)
        val content = extractContent(smsBody) ?: "SMS Transaction"
        
        return Transaction(
            amount = amount,
            content = content,
            category = category,
            source = TransactionSource.SMS,
            rawBody = smsBody,
            isExpense = isExpense
        )
    }
    
    /**
     * Parse notification text to extract transaction data.
     * 
     * @param title Notification title
     * @param text Notification text/content
     * @param packageName App package name
     * @return Transaction if parsing successful, null otherwise
     */
    fun parseNotification(title: String, text: String, packageName: String): Transaction? {
        val combined = "$title $text"

        // Use specialized parser for VietinBank
        if (isVietinBankPackage(packageName)) {
            return parseVietinBankNotification(combined)
        }

        val amount = extractAmount(combined)
        if (amount == null || amount == 0L) return null
        
        // Try to get explicit expense status from bank-specific patterns
        val isExpense = detectIfExpense(combined, packageName)
        val category = detectCategory(combined)
        val bankName = BANKING_PACKAGES[packageName] ?: "Unknown"
        val content = extractContent(combined) ?: "$bankName Transaction"
        
        return Transaction(
            amount = amount,
            content = content,
            category = category,
            source = TransactionSource.NOTIFICATION,
            rawBody = combined,
            isExpense = isExpense
        )
    }
    
    /**
     * Check if a package name belongs to a known banking app.
     */
    fun isBankingApp(packageName: String): Boolean {
        return BANKING_PACKAGES.containsKey(packageName) || isVietinBankPackage(packageName)
    }

    /**
     * Check if package is VietinBank.
     */
    fun isVietinBankPackage(packageName: String): Boolean {
        return packageName.contains("vietinbank", ignoreCase = true) ||
               packageName.contains("ipay", ignoreCase = true)
    }

    /**
     * Parse VietinBank/iPay notification.
     * Format:
     * Thời gian: 21/01/2026 13:03
     * Tài khoản: 1038***
     * Giao dịch: -6,000VND
     * Số dư hiện tại: ***VND
     * Nội dung: ...text...; tai iPay
     */
    private fun parseVietinBankNotification(text: String): Transaction? {
        // Extract amount with sign
        val amountMatch = VIETINBANK_PATTERN.find(text)
        if (amountMatch == null) {
            // Fallback to generic pattern
            val amount = extractAmount(text) ?: return null
            if (amount == 0L) return null

            return Transaction(
                amount = amount,
                content = extractContent(text) ?: "VietinBank Transaction",
                category = detectCategory(text),
                source = TransactionSource.NOTIFICATION,
                rawBody = text,
                isExpense = detectIfExpense(text)
            )
        }

        val sign = amountMatch.groupValues[1]
        val amountStr = amountMatch.groupValues[2]
        val amount = parseAmountString(amountStr) ?: return null
        if (amount == 0L) return null

        // Determine expense/income from sign
        val isExpense = sign == "-" || (sign.isEmpty() && detectIfExpense(text))

        // Extract content from "Nội dung: ..."
        val content = extractVietinBankContent(text) ?: "VietinBank Transaction"

        // Detect category from content
        val category = detectCategory(content)

        return Transaction(
            amount = amount,
            content = content,
            category = category,
            source = TransactionSource.NOTIFICATION,
            rawBody = text,
            isExpense = isExpense
        )
    }

    /**
     * Extract content specifically from VietinBank format.
     */
    private fun extractVietinBankContent(text: String): String? {
        VIETINBANK_CONTENT_PATTERN.find(text)?.let {
            var content = it.groupValues[1].trim()
            // Clean up common suffixes
            content = content
                .replace(Regex(";?\\s*tai\\s*iPay\\s*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex(";?\\s*tại\\s*iPay\\s*$", RegexOption.IGNORE_CASE), "")
                .trim()
            if (content.isNotBlank() && content.length >= 2) {
                return content
            }
        }
        return null
    }
    
    // ==================== PRIVATE HELPERS ====================
    
    /**
     * Extract amount from text using various patterns.
     */
    private fun extractAmount(text: String): Long? {
        // Try specific bank patterns first
        val patterns = listOf(
            VIETINBANK_PATTERN,  // VietinBank first (more specific)
            VCB_PATTERN, VCB_PATTERN_2,
            MOMO_PATTERN,
            TCB_PATTERN, TCB_PATTERN_2,
            MB_PATTERN,
            BIDV_PATTERN,
            GENERIC_AMOUNT_PATTERN
        )
        
        for (pattern in patterns) {
            val match = pattern.find(text)
            if (match != null) {
                val amountStr = if (match.groupValues.size > 2) {
                    match.groupValues[2]
                } else {
                    match.groupValues[1]
                }
                return parseAmountString(amountStr)
            }
        }
        
        return null
    }
    
    /**
     * Clean and parse amount string to Long.
     * Handles formats like "1,234,567" or "1.234.567" or "1234567"
     */
    private fun parseAmountString(amountStr: String): Long? {
        return try {
            // Remove all non-digit characters except decimal point
            val cleaned = amountStr
                .replace(",", "")
                .replace(".", "")
                .replace(" ", "")
            cleaned.toLongOrNull()
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Detect if the transaction is an expense or income.
     * Prioritizes explicit signs (+/-) and specific multi-word keywords.
     */
    private fun detectIfExpense(text: String, packageName: String? = null): Boolean {
        val lowerText = text.lowercase()
        
        // 1. Check for explicit signs (+/-)
        if (lowerText.contains("+")) return false
        if (lowerText.contains("-")) return true

        // 2. Specific multi-word Income indicators (High priority)
        val strongIncomeKeywords = listOf(
            "nhận tiền", "tiền vào", "nạp tiền", "hoàn tiền", "chuyển khoản đến",
            "đã nhận", "received from", "credited to", "tiền về"
        )
        if (strongIncomeKeywords.any { lowerText.contains(it) }) return false

        // 3. Package-specific logic
        if (packageName == "com.vn.momo") {
            if (lowerText.contains("bạn đã nhận")) return false
            if (lowerText.contains("hoàn tiền")) return false
        }

        // 4. Single-word Income indicators
        val incomeKeywords = listOf(
            "nhận", "received", "credited", "cộng", "lương", "salary", "bonus", "thưởng"
        )
        
        // 5. Expense indicators
        val expenseKeywords = listOf(
            "thanh toán", "chuyển tiền", "đã chuyển", "trừ", "payment", "debited",
            "rút tiền", "withdraw", "mua", "purchase", "shopping", "chi tiêu"
        )
        
        val hasIncome = incomeKeywords.any { lowerText.contains(it) }
        val hasExpense = expenseKeywords.any { lowerText.contains(it) }
        
        // If has explicit income indicator, it's not expense
        if (hasIncome && !hasExpense) return false
        if (hasExpense && !hasIncome) return true
        
        // If both present, check position (usually start of text is more important)
        if (hasIncome && hasExpense) {
            val incomeIndex = incomeKeywords.map { lowerText.indexOf(it) }.filter { it != -1 }.minOrNull() ?: Int.MAX_VALUE
            val expenseIndex = expenseKeywords.map { lowerText.indexOf(it) }.filter { it != -1 }.minOrNull() ?: Int.MAX_VALUE
            return expenseIndex < incomeIndex
        }

        // Default to expense for banking notifications as they are mostly spending
        return true
    }
    
    /**
     * Detect category based on keywords in text.
     */
    private fun detectCategory(text: String): String {
        val lowerText = text.lowercase()
        
        for ((category, keywords) in CATEGORY_KEYWORDS) {
            if (keywords.any { lowerText.contains(it) }) {
                return category
            }
        }
        
        return "General"
    }
    
    /**
     * Extract meaningful content/description from text.
     */
    private fun extractContent(text: String): String? {
        // Try VietinBank pattern first: "Nội dung: ...text...; tai iPay"
        VIETINBANK_CONTENT_PATTERN.find(text)?.let {
            val content = it.groupValues[1].trim()
                .removeSuffix("tai iPay")
                .removeSuffix("; tai iPay")
                .trim()
            if (content.isNotBlank() && content.length in 2..100) {
                return content
            }
        }

        // Try to extract merchant name from Momo pattern
        MOMO_MERCHANT_PATTERN.find(text)?.let {
            return it.groupValues[1].trim()
        }
        
        // Shopee/Delivery patterns
        // "Đơn hàng 230125... đã được giao thành công" -> "Đơn hàng 230125..."
        if (text.contains("Shopee", ignoreCase = true) || text.contains("đơn hàng", ignoreCase = true)) {
            val orderMatch = """(Đơn hàng .+?)(?:đã|detected|giao|thành công|$)""".toRegex(RegexOption.IGNORE_CASE).find(text)
            orderMatch?.let { return it.groupValues[1].trim() }
        }
        
        // Try to find content after common separators
        val contentPatterns = listOf(
            """ND:?\s*(.+?)(?:\.|;|$)""".toRegex(),       // ND: content
            """Nội dung:?\s*(.+?)(?:\.|;|$)""".toRegex(), // Nội dung: content
            """cho\s+(.+?)(?:\s+số|\.|;|$)""".toRegex(),   // cho [merchant]
            """đến\s+(.+?)(?:\s+số|\.|;|$)""".toRegex(),   // đến [merchant]
            """tại\s+(.+?)(?:\s+số|\.|;|$)""".toRegex()    // tại [merchant]
        )
        
        for (pattern in contentPatterns) {
            pattern.find(text)?.let {
                val content = it.groupValues[1].trim()
                if (content.length in 3..100) {
                    return content
                }
            }
        }
        
        return null
    }
}
