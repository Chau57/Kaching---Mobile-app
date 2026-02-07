package com.chulo.kaching.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import java.util.Calendar
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.from

/**
 * Repository for Transaction data.
 * Provides a clean API for data access to the rest of the application.
 */
class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val authRepository: AuthRepository
) {
    private val postgrest = SupabaseModule.client.postgrest

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun <T> userScopedFlow(provider: (String) -> Flow<T>, default: T): Flow<T> {
        return authRepository.sessionStatus.flatMapLatest { status ->
            when (status) {
                is io.github.jan.supabase.gotrue.SessionStatus.Authenticated -> {
                    authRepository.effectiveUserId?.let { provider(it) } ?: flowOf(default)
                }
                is io.github.jan.supabase.gotrue.SessionStatus.NotAuthenticated -> flowOf(default)
                else -> flowOf(default)
            }
        }
    }

    val allTransactions: Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getAllTransactions(userId) },
        default = emptyList()
    )
    
    val totalBalance: Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalBalance(userId) },
        default = 0L
    )
    
    private fun getMonthStartTimestamp(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    
    fun getTotalSpendingThisMonth(): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalSpendingThisMonth(userId, getMonthStartTimestamp()) },
        default = 0L
    )
    
    fun getTotalIncomeThisMonth(): Flow<Long> = userScopedFlow(
        provider = { userId -> transactionDao.getTotalIncomeThisMonth(userId, getMonthStartTimestamp()) },
        default = 0L
    )
    
    fun getRecentTransactions(limit: Int = 10): Flow<List<Transaction>> = userScopedFlow(
        provider = { userId -> transactionDao.getRecentTransactions(userId, limit) },
        default = emptyList()
    )
    
    // ==================== CRUD OPERATIONS ====================
    
    suspend fun insert(transaction: Transaction): Long {
        val userId = authRepository.effectiveUserId ?: return -1L

        val transactionWithUser = transaction.copy(
            userId = userId,
            updatedAt = System.currentTimeMillis()
        )
        
        if (isDuplicate(transactionWithUser.amount, transactionWithUser.timestamp)) {
            return -1L
        }
        
        val localId = transactionDao.insert(transactionWithUser)

        // Sync to Supabase
        try {
            val remoteTransaction = SyncRemoteTransaction(
                id = null,
                userId = userId,
                amount = transactionWithUser.amount,
                content = transactionWithUser.content,
                category = transactionWithUser.category,
                timestamp = transactionWithUser.timestamp,
                source = transactionWithUser.source.name,
                isExpense = transactionWithUser.isExpense,
                walletType = transactionWithUser.walletType.name
            )

            val result = postgrest.from("transactions").insert(remoteTransaction) {
                select()
            }.decodeSingleOrNull<SyncRemoteTransaction>()

            if (result?.id != null) {
                transactionDao.update(transactionWithUser.copy(
                    id = localId.toInt(),
                    remoteId = result.id.toString()
                ))
            }
        } catch (e: Exception) {
            Log.e("TransactionRepo", "Supabase insert failed: ${e.message}")
        }
        
        return localId
    }
    
    suspend fun update(transaction: Transaction) {
        val userId = authRepository.effectiveUserId ?: return

        if (transaction.userId != null && transaction.userId != userId) return

        val transactionToUpdate = transaction.copy(userId = transaction.userId ?: userId)
        transactionDao.update(transactionToUpdate)

        // Update Supabase
        try {
            val remoteId = transactionToUpdate.remoteId?.toLongOrNull() ?: return

            val remoteTransaction = SyncRemoteTransaction(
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
        } catch (e: Exception) {
            Log.e("TransactionRepo", "Supabase update failed: ${e.message}")
        }
    }

    suspend fun delete(transaction: Transaction) {
        val userId = authRepository.effectiveUserId ?: return
        if (transaction.userId != userId && transaction.userId != null) return

        transactionDao.delete(transaction)

        try {
            val remoteId = transaction.remoteId?.toLongOrNull() ?: return
            postgrest.from("transactions").delete {
                filter { eq("id", remoteId) }
            }
        } catch (e: Exception) {
            Log.e("TransactionRepo", "Supabase delete failed: ${e.message}")
        }
    }

    suspend fun deleteById(id: Int) {
        val userId = authRepository.effectiveUserId ?: return
        val transaction = transactionDao.getTransactionById(id, userId)
        if (transaction != null) {
            delete(transaction)
        } else {
            transactionDao.deleteById(id)
        }
    }

    suspend fun getById(id: Int): Transaction? {
        return authRepository.effectiveUserId?.let { transactionDao.getTransactionById(id, it) }
    }

    private suspend fun isDuplicate(amount: Long, timestamp: Long): Boolean {
        val userId = authRepository.effectiveUserId ?: return false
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
