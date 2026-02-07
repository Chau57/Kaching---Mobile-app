package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Entity representing a pending transaction that requires user approval.
 * Mirrors Transaction entity but stored separately.
 */
@Entity(tableName = "pending_transactions")
@Serializable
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
    
    // User ID for multi-user support
    @SerialName("user_id")
    val userId: String? = null,

    // Additional metadata for pending state
    val detectedAt: Long = System.currentTimeMillis(),
    
    // Sync-related fields for Supabase
    val remoteId: Long? = null,
    val isSynced: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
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
            userId = userId,
            walletType = WalletType.CASH // Default to Cash for now
        )
    }
}
