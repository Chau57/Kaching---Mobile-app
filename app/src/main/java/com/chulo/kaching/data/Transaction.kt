package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Entity representing a financial transaction.
 * Stores all transaction data including amount, category, source, and metadata.
 */
@Entity(tableName = "transactions")
@Serializable
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    
    /** Amount in smallest currency unit (e.g., cents, đồng) */
    val amount: Long,
    
    /** Description or note for the transaction */
    val content: String,
    
    /** Category of the transaction (e.g., "Food & Dining", "Transport") */
    val category: String = "General",
    
    /** Timestamp when the transaction was recorded */
    val timestamp: Long = System.currentTimeMillis(),
    
    /** Source of the transaction (MANUAL, SMS, NOTIFICATION, OCR, VOICE) */
    val source: TransactionSource,
    
    /** Original raw text from SMS/Notification for debugging purposes */
    val rawBody: String? = null,
    
    /** Whether this is an expense (negative) or income (positive) */
    @SerialName("is_expense")
    val isExpense: Boolean = true,

    // Sync Fields
    val remoteId: String? = null,
    @SerialName("user_id")
    val userId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    
    /** Type of wallet used for this transaction */
    @SerialName("wallet_type")
    val walletType: WalletType = WalletType.CASH
)

enum class WalletType {
    CASH, DIGITAL
}
