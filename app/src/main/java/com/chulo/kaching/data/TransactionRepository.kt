package com.chulo.kaching.data

import kotlinx.coroutines.flow.Flow
import java.util.Calendar

/**
 * Repository for Transaction data.
 * Provides a clean API for data access to the rest of the application.
 */
class TransactionRepository(private val transactionDao: TransactionDao) {
    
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
        return transactionDao.insert(transaction)
    }
    
    suspend fun update(transaction: Transaction) {
        transactionDao.update(transaction)
    }
    
    suspend fun delete(transaction: Transaction) {
        transactionDao.delete(transaction)
    }
    
    suspend fun deleteById(id: Int) {
        transactionDao.deleteById(id)
    }
    
    suspend fun getById(id: Int): Transaction? {
        return transactionDao.getTransactionById(id)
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
