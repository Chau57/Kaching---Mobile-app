package com.chulo.kaching.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for Transaction entity.
 * Provides all database operations for transactions.
 */
@Dao
interface TransactionDao {
    
    // ==================== INSERT ====================
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(transaction: Transaction): Long
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(transactions: List<Transaction>)
    
    // ==================== UPDATE ====================
    
    @Update
    suspend fun update(transaction: Transaction)
    
    // ==================== DELETE ====================
    
    @Delete
    suspend fun delete(transaction: Transaction)
    
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Int)
    
    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
    
    // ==================== QUERIES ====================
    
    /** Get all transactions ordered by timestamp (newest first) for specific user */
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestamp DESC")
    fun getAllTransactions(userId: String): Flow<List<Transaction>>

    /** Get all transactions synchronously for SyncManager */
    @Query("SELECT * FROM transactions WHERE userId = :userId")
    suspend fun getAllTransactionsSync(userId: String): List<Transaction>

    /** Get transactions that need syncing (new or modified) */
    @Query("SELECT * FROM transactions WHERE (remoteId IS NULL OR updatedAt > :lastSyncTime) AND userId = :userId")
    suspend fun getUnsyncedTransactions(userId: String, lastSyncTime: Long): List<Transaction>
    
    /** Get transaction by ID (scoped to user for security, though ID is unique) */
    @Query("SELECT * FROM transactions WHERE id = :id AND userId = :userId")
    suspend fun getTransactionById(id: Int, userId: String): Transaction?

    /** Get transaction by Remote ID */
    @Query("SELECT * FROM transactions WHERE remoteId = :remoteId")
    suspend fun getTransactionByRemoteId(remoteId: String): Transaction?
    
    /** Get transactions within a date range */
    @Query("SELECT * FROM transactions WHERE userId = :userId AND timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun getTransactionsByDateRange(userId: String, startTime: Long, endTime: Long): Flow<List<Transaction>>
    
    /** Get transactions for current month */
    @Query("""
        SELECT * FROM transactions 
        WHERE userId = :userId 
        AND timestamp >= :monthStart 
        ORDER BY timestamp DESC
    """)
    fun getTransactionsThisMonth(userId: String, monthStart: Long): Flow<List<Transaction>>
    
    /** Get recent transactions (limit) */
    @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentTransactions(userId: String, limit: Int): Flow<List<Transaction>>
    
    // ==================== AGGREGATIONS ====================
    
    /** Get total spending (expenses only) for current month */
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE userId = :userId 
        AND isExpense = 1 
        AND timestamp >= :monthStart
    """)
    fun getTotalSpendingThisMonth(userId: String, monthStart: Long): Flow<Long>
    
    /** Get total income for current month */
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE userId = :userId 
        AND isExpense = 0 
        AND timestamp >= :monthStart
    """)
    fun getTotalIncomeThisMonth(userId: String, monthStart: Long): Flow<Long>
    
    /** Get spending by category */
    @Query("""
        SELECT category, SUM(amount) as total, COUNT(*) as count 
        FROM transactions 
        WHERE userId = :userId 
        AND isExpense = 1 
        AND timestamp >= :monthStart
        GROUP BY category 
        ORDER BY total DESC
    """)
    fun getSpendingByCategory(userId: String, monthStart: Long): Flow<List<CategoryTotal>>
    
    /** Get total balance (income - expenses) */
    @Query("""
        SELECT (
            (SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND isExpense = 0) - 
            (SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND isExpense = 1)
        )
    """)
    fun getTotalBalance(userId: String): Flow<Long>
    
    // ==================== DEDUPLICATION ====================
    
    /** Find potential duplicates within time window */
    @Query("""
        SELECT * FROM transactions 
        WHERE userId = :userId
        AND amount = :amount 
        AND ABS(timestamp - :timestamp) < :windowMs
        LIMIT 1
    """)
    suspend fun findDuplicate(userId: String, amount: Long, timestamp: Long, windowMs: Long = 120000): Transaction?
    
    // ==================== SEARCH ====================
    
    @Query("SELECT * FROM transactions WHERE userId = :userId AND content LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchTransactions(userId: String, query: String): Flow<List<Transaction>>
    
    @Query("SELECT * FROM transactions WHERE userId = :userId AND category = :category ORDER BY timestamp DESC")
    fun getTransactionsByCategory(userId: String, category: String): Flow<List<Transaction>>

    // ==================== WALLET SPECIFIC ====================

    @Query("SELECT * FROM transactions WHERE userId = :userId AND walletType = :walletType ORDER BY timestamp DESC")
    fun getTransactionsByWallet(userId: String, walletType: WalletType): Flow<List<Transaction>>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE userId = :userId 
        AND isExpense = 1 
        AND walletType = :walletType
    """)
    fun getTotalExpenseByWallet(userId: String, walletType: WalletType): Flow<Long>

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE userId = :userId 
        AND isExpense = 0 
        AND walletType = :walletType
    """)
    fun getTotalIncomeByWallet(userId: String, walletType: WalletType): Flow<Long>

    @Query("""
        SELECT (
            (SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND isExpense = 0 AND walletType = :walletType) - 
            (SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE userId = :userId AND isExpense = 1 AND walletType = :walletType)
        )
    """)
    fun getTotalBalanceByWallet(userId: String, walletType: WalletType): Flow<Long>
}
