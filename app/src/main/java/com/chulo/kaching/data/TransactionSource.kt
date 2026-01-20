package com.chulo.kaching.data

/**
 * Enum representing the source of a transaction.
 */
enum class TransactionSource {
    MANUAL,      // Manually entered by user
    SMS,         // Parsed from bank SMS
    NOTIFICATION,// Parsed from banking app notification
    OCR,         // Scanned from receipt
    VOICE        // Voice input
}
