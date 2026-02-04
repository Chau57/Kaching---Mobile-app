package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a pending transaction that requires user approval.
 * Mirrors Transaction entity but stored separately.
 */
@Entity(tableName = "pending_transactions")
data class PendingTransaction(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    val amount: Long,
    val content: String,
    val category: String = "General",
    val timestamp: Long = System.currentTimeMillis(),
    val source: TransactionSource,
    val rawBody: String? = null,
    val isExpense: Boolean = true,
    
    // Additional metadata for pending state
    val detectedAt: Long = System.currentTimeMillis()
) {
    /**
     * Convert to a real Transaction object.
     */
    fun toTransaction(): Transaction {
        return Transaction(
            amount = amount,
            content = content,
            category = category,
            timestamp = timestamp,
            source = source,
            rawBody = rawBody,
            isExpense = isExpense,
            walletType = WalletType.CASH // Default to Cash for now
        )
    }
}
