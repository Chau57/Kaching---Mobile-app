package com.chulo.kaching.data

import kotlinx.coroutines.flow.Flow
import java.util.Calendar
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.postgrest.from

/**
 * Repository for Transaction data.
 * Provides a clean API for data access to the rest of the application.
 */
class TransactionRepository(private val transactionDao: TransactionDao) {
    
    // Supabase dependencies
    private val postgrest = SupabaseModule.client.postgrest
    private val auth = SupabaseModule.client.auth

    // ==================== OBSERVABLE DATA ====================
    
    /** All transactions as Flow */
    val allTransactions: Flow<List<Transaction>> = transactionDao.getAllTransactions()
    
    /** Total balance as Flow */
    val totalBalance: Flow<Long> = transactionDao.getTotalBalance()
    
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
    fun getTotalSpendingThisMonth(): Flow<Long> {
        return transactionDao.getTotalSpendingThisMonth(getMonthStartTimestamp())
    }
    
    /** Total income this month */
    fun getTotalIncomeThisMonth(): Flow<Long> {
        return transactionDao.getTotalIncomeThisMonth(getMonthStartTimestamp())
    }
    
    /** Spending by category this month */
    fun getSpendingByCategory(): Flow<List<CategoryTotal>> {
        return transactionDao.getSpendingByCategory(getMonthStartTimestamp())
    }
    
    /** Transactions this month */
    fun getTransactionsThisMonth(): Flow<List<Transaction>> {
        return transactionDao.getTransactionsThisMonth(getMonthStartTimestamp())
    }
    
    /** Recent transactions */
    fun getRecentTransactions(limit: Int = 10): Flow<List<Transaction>> {
        return transactionDao.getRecentTransactions(limit)
    }
    
    // ==================== CRUD OPERATIONS ====================
    
    suspend fun insert(transaction: Transaction): Long {
        // Prepare transaction with current user ID
        val userId = auth.currentUserOrNull()?.id
        val transactionWithUser = transaction.copy(
            userId = userId, // Ensure userId is attached for RLS
            updatedAt = System.currentTimeMillis()
        )
        
        val localId = transactionDao.insert(transactionWithUser)
        
        // Sync to Cloud
        if (userId != null) {
            try {
                // We use a DTO or the entity directly if it matches correctly
                // Ideally, exclude 'id' (local auto-inc) or handle it carefully. 
                // For simplicity here, we rely on Supabase ignoring the 'id' if generated or mapping it differently.
                // However, usually better to send everything EXCEPT the local int ID.
                
                // Fire and forget or simple await
                postgrest.from("transactions").insert(transactionWithUser)
            } catch (e: Exception) {
                e.printStackTrace()
                // Mark for pending sync? For now just log error.
            }
        }
        
        return localId
    }
    
    suspend fun update(transaction: Transaction) {
        transactionDao.update(transaction)
        // TODO: Implement Cloud Update
    }
    
    suspend fun delete(transaction: Transaction) {
        transactionDao.delete(transaction)
         // TODO: Implement Cloud Delete
    }
    
    suspend fun deleteById(id: Int) {
        transactionDao.deleteById(id)
    }
    
    suspend fun getById(id: Int): Transaction? {
        return transactionDao.getTransactionById(id)
    }

    /**
     * Sync transactions between Cloud and Local
     */
    suspend fun syncTransactions() {
        val userId = auth.currentUserOrNull()?.id ?: return
        
        try {
            // Fetch remote transactions
            val remoteTransactions = postgrest.from("transactions")
                .select()
                .decodeList<Transaction>()

            // Simple merging policy: Overwrite local if remote exists? 
            // Or just insert missing ones. 
            // For this phase, we'll just insert/update local DB with what we find remotely.
            // CAUTION: This might duplicate if 'remoteId' logic isn't strictly enforced.
            // Assuming for now user just wants to see their cloud data.
            
            if (remoteTransactions.isNotEmpty()) {
                // transactionDao.insertAll(remoteTransactions)  // Need insertAll or iterate
                for (tx in remoteTransactions) {
                     // Check if exists by some criteria? Or just insert.
                     // Since local ID is AutoInc, inserting a new Object creates a new Row.
                     // We probably need a better dedup logic (e.g., match by timestamp + amount + content).
                     
                     if (!isDuplicate(tx.amount, tx.timestamp)) {
                         transactionDao.insert(tx)
                     }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
    
    // ==================== DEDUPLICATION ====================
    
    /**
     * Check if a similar transaction exists within 2-minute window.
     * Used to prevent duplicate entries from SMS and notifications.
     * 
     * @param amount Transaction amount
     * @param timestamp Transaction timestamp
     * @return true if duplicate exists
     */
    suspend fun isDuplicate(amount: Long, timestamp: Long): Boolean {
        return transactionDao.findDuplicate(amount, timestamp) != null
    }
    
    /**
     * Insert transaction only if it's not a duplicate.
     * 
     * @param transaction Transaction to insert
     * @return ID of inserted transaction, or -1 if duplicate
     */
    suspend fun insertIfNotDuplicate(transaction: Transaction): Long {
        if (isDuplicate(transaction.amount, transaction.timestamp)) {
            return -1
        }
        return insert(transaction)
    }
    
    // ==================== SEARCH ====================
    
    fun search(query: String): Flow<List<Transaction>> {
        return transactionDao.searchTransactions(query)
    }
    
    fun getByCategory(category: String): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByCategory(category)
    }
    
    fun getByDateRange(startTime: Long, endTime: Long): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByDateRange(startTime, endTime)
    }
 
    // ==================== WALLET SPECIFIC ====================
 
    fun getWalletBalance(type: WalletType): Flow<Long> {
        return transactionDao.getTotalBalanceByWallet(type)
    }
 
    fun getWalletIncome(type: WalletType): Flow<Long> {
        return transactionDao.getTotalIncomeByWallet(type)
    }
 
    fun getWalletExpense(type: WalletType): Flow<Long> {
        return transactionDao.getTotalExpenseByWallet(type)
    }
 
    fun getWalletTransactions(type: WalletType): Flow<List<Transaction>> {
        return transactionDao.getTransactionsByWallet(type)
    }
}
