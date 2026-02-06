package com.chulo.kaching.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.Calendar
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.from
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * DTO for remote transactions - MUST match Supabase schema EXACTLY
 * Columns from user's schema: id, amount, content, category, timestamp, source, is_expense, wallet_type, user_id
 * Defined at package level for proper Kotlin serialization support
 */
@Serializable
data class RepositoryRemoteTransaction(
    val id: Long? = null, // Supabase int8 - auto-generated
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val content: String,
    val category: String,
    val timestamp: Long,
    val source: String,
    @SerialName("is_expense") val isExpense: Boolean,
    @SerialName("wallet_type") val walletType: String? = "CASH" // Nullable to handle null from DB
)

/**
 * Repository for Transaction data.
 * Provides a clean API for data access to the rest of the application.
 */
class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val authRepository: AuthRepository
) {

    // Supabase dependencies
    private val postgrest = SupabaseModule.client.postgrest
    // auth is now accessed via authRepository

    // ==================== OBSERVABLE DATA ====================
    
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun <T> userScopedFlow(provider: (String) -> Flow<T>, default: T): Flow<T> {
        return authRepository.sessionStatus.flatMapLatest {
            val userId = authRepository.currentUserId
            if (userId != null) {
                provider(userId)
            } else {
                kotlinx.coroutines.flow.flowOf(default)
            }
        }
    }

    /** All transactions as Flow */
    val allTransactions: Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getAllTransactions(userId) },
        default = emptyList()
    )
    
    /** Total balance as Flow */
    val totalBalance: Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalBalance(userId) },
        default = 0L
    )
    
    /** Get start of current month timestamp */
    private fun getMonthStartTimestamp(): Long {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.DAY_OF_MONTH, 1)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return calendar.timeInMillis
    }
    
    /** Total spending this month */
    fun getTotalSpendingThisMonth(): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalSpendingThisMonth(userId, getMonthStartTimestamp()) },
        default = 0L
    )
    
    /** Total income this month */
    fun getTotalIncomeThisMonth(): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalIncomeThisMonth(userId, getMonthStartTimestamp()) },
        default = 0L
    )
    
    /** Spending by category this month */
    fun getSpendingByCategory(): Flow<List<CategoryTotal>> = userScopedFlow(
        provider = { userId -> transactionDao.getSpendingByCategory(userId, getMonthStartTimestamp()) },
        default = emptyList()
    )
    
    /** Transactions this month */
    fun getTransactionsThisMonth(): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getTransactionsThisMonth(userId, getMonthStartTimestamp()) },
        default = emptyList()
    )
    
    /** Recent transactions */
    fun getRecentTransactions(limit: Int = 10): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getRecentTransactions(userId, limit) },
        default = emptyList()
    )
    
    // ==================== CRUD OPERATIONS ====================
    
    suspend fun insert(transaction: Transaction): Long {
        // Prepare transaction with current user ID
        val userId = authRepository.currentUserId ?: run {
            android.util.Log.e("TransactionRepo", "INSERT FAILED: No current user ID!")
            return -1L // Prevent insert if no user
        }
        
        android.util.Log.d("TransactionRepo", "Inserting transaction for user=$userId, amount=${transaction.amount}")
        
        val transactionWithUser = transaction.copy(
            userId = userId, // Ensure userId is attached for RLS
            updatedAt = System.currentTimeMillis()
        )
        
        // Check for duplicate with user context
        if (isDuplicate(transactionWithUser.amount, transactionWithUser.timestamp)) {
            android.util.Log.w("TransactionRepo", "Insert skipped: Duplicate detected")
            return -1L
        }
        
        // First save to local Room DB
        val localId = transactionDao.insert(transactionWithUser)
        android.util.Log.d("TransactionRepo", "Saved to local Room DB with id=$localId")
        
        // Sync to Cloud using proper DTO format
        try {
            val remoteTransaction = RepositoryRemoteTransaction(
                id = null, // Let Supabase generate ID
                userId = userId,
                amount = transactionWithUser.amount,
                content = transactionWithUser.content,
                category = transactionWithUser.category,
                timestamp = transactionWithUser.timestamp,
                source = transactionWithUser.source.name,
                isExpense = transactionWithUser.isExpense,
                walletType = transactionWithUser.walletType.name
            )

            android.util.Log.d("TransactionRepo", "Pushing to Supabase...")
            
            // Insert to Supabase and get the generated remote ID
            val result = postgrest.from("transactions").insert(remoteTransaction) {
                select()
            }.decodeSingleOrNull<RepositoryRemoteTransaction>()

            android.util.Log.d("TransactionRepo", "Supabase returned id=${result?.id}")
            
            // Update local record with remote ID for future sync
            if (result?.id != null) {
                transactionDao.update(transactionWithUser.copy(
                    id = localId.toInt(),
                    remoteId = result.id.toString()
                ))
                android.util.Log.d("TransactionRepo", "Updated local record with remoteId=${result.id}")
            } else {
                android.util.Log.w("TransactionRepo", "Supabase insert did NOT return an ID. Check RLS policies!")
            }
        } catch (e: Exception) {
            android.util.Log.e("TransactionRepo", "SUPABASE INSERT FAILED: ${e.message}", e)
            // Transaction is still saved locally, will sync later via SyncManager
        }
        
        return localId
    }
    
    suspend fun update(transaction: Transaction) {
        val userId = authRepository.currentUserId
        if (userId == null) {
            android.util.Log.e("TransactionRepo", "UPDATE FAILED: No current user ID!")
            return
        }

        // Allow update if transaction belongs to current user OR if it's a legacy transaction with null userId
        if (transaction.userId != null && transaction.userId != userId) {
            android.util.Log.e("TransactionRepo", "UPDATE FAILED: Transaction belongs to different user")
            return
        }

        // Ensure userId is set for legacy transactions
        val transactionToUpdate = if (transaction.userId == null) {
            transaction.copy(userId = userId)
        } else {
            transaction
        }

        // 1. Update Local
        transactionDao.update(transactionToUpdate)

        // 2. Update Cloud
        try {
            // If it doesn't have a remote ID, we can't update it yet (SyncManager will handle it)
            val remoteIdStr = transactionToUpdate.remoteId ?: return
            val remoteId = remoteIdStr.toLongOrNull() ?: return

            android.util.Log.d("TransactionRepo", "Updating Supabase transaction id=$remoteId")

            // Use simplified DTO, and set ID=null to avoid including it in the body (IDENTITY column)
            val remoteTransaction = RepositoryRemoteTransaction(
                id = null,
                userId = userId,
                amount = transactionToUpdate.amount,
                content = transactionToUpdate.content,
                category = transactionToUpdate.category,
                timestamp = transactionToUpdate.timestamp,
                source = transactionToUpdate.source.name,
                isExpense = transactionToUpdate.isExpense,
                walletType = transactionToUpdate.walletType.name
            )

            postgrest.from("transactions").update(remoteTransaction) {
                filter { eq("id", remoteId) }
            }
            android.util.Log.d("TransactionRepo", "Supabase update successful")
        } catch (e: Exception) {
            android.util.Log.e("TransactionRepo", "Failed to update Supabase transaction: ${e.message}", e)
        }
    }
    
    suspend fun delete(transaction: Transaction) {
        val userId = authRepository.currentUserId
        if (userId != null && (transaction.userId == userId || transaction.userId == null)) {
             // 1. Delete Local
             transactionDao.delete(transaction)
             
             // 2. Delete Remote
             try {
                 val remoteIdStr = transaction.remoteId ?: return
                 // Verify parsing
                 val remoteId = remoteIdStr.toLongOrNull() ?: return
                 
                 android.util.Log.d("TransactionRepo", "Deleting Supabase transaction id=$remoteId")
                 
                 postgrest.from("transactions").delete {
                     filter { eq("id", remoteId) }
                 }
                 android.util.Log.d("TransactionRepo", "Supabase delete successful")
             } catch (e: Exception) {
                 android.util.Log.e("TransactionRepo", "Failed to delete Supabase transaction: ${e.message}", e)
             }
        }
    }
    
    suspend fun deleteById(id: Int) {
        val userId = authRepository.currentUserId
        if (userId != null) {
            // Fetch the full transaction to get remoteId for Supabase deletion
            val transaction = transactionDao.getTransactionById(id, userId)
            if (transaction != null) {
                // Use delete() which handles both local and remote deletion
                delete(transaction)
            } else {
                // Fallback: delete locally anyway (might be orphaned record)
                transactionDao.deleteById(id)
            }
        }
    }
    suspend fun getById(id: Int): Transaction? {
        val userId = authRepository.currentUserId ?: return null
        return transactionDao.getTransactionById(id, userId)
    }

    /**
     * Sync transactions between Cloud and Local
     */
    // Deprecated syncTransactions removed. Use SyncManager.syncTransactions instead.
    
    // ==================== DEDUPLICATION ====================
    
    suspend fun isDuplicate(amount: Long, timestamp: Long): Boolean {
        val userId = authRepository.currentUserId ?: return false
        return transactionDao.findDuplicate(userId, amount, timestamp) != null
    }
    
    suspend fun insertIfNotDuplicate(transaction: Transaction): Long {
        return insert(transaction)
    }
    
    // ==================== SEARCH ====================
    
    fun search(query: String): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.searchTransactions(userId, query) },
        default = emptyList()
    )
    
    fun getByCategory(category: String): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getTransactionsByCategory(userId, category) },
        default = emptyList()
    )
    
    fun getByDateRange(startTime: Long, endTime: Long): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getTransactionsByDateRange(userId, startTime, endTime) },
        default = emptyList()
    )
 
    // ==================== WALLET SPECIFIC ====================
 
    fun getWalletBalance(type: WalletType): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalBalanceByWallet(userId, type) },
        default = 0L
    )
 
    fun getWalletIncome(type: WalletType): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalIncomeByWallet(userId, type) },
        default = 0L
    )
 
    fun getWalletExpense(type: WalletType): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalExpenseByWallet(userId, type) },
        default = 0L
    )
 
    fun getWalletTransactions(type: WalletType): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getTransactionsByWallet(userId, type) },
        default = emptyList()
    )
}
