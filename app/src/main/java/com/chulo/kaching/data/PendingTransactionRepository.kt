package com.chulo.kaching.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Repository for managing pending transactions.
 */
class PendingTransactionRepository(
    private val pendingDao: PendingTransactionDao,
    private val transactionDao: TransactionDao
) {

    /**
     * Get all pending transactions.
     */
    suspend fun getAllPending(): List<PendingTransaction> = withContext(Dispatchers.IO) {
        pendingDao.getAll()
    }

    /**
     * Get count of pending transactions.
     */
    suspend fun getPendingCount(): Int = withContext(Dispatchers.IO) {
        pendingDao.getCount()
    }

    /**
     * Get all pending transactions as Flow.
     */
    fun getAllPendingFlow(): kotlinx.coroutines.flow.Flow<List<PendingTransaction>> {
        return pendingDao.getAllFlow()
    }

    /**
     * Approve a pending transaction: move to main table and remove from pending.
     */
    suspend fun approveTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val transaction = pendingTransaction.toTransaction()
        transactionDao.insert(transaction)
        pendingDao.delete(pendingTransaction)
    }

    /**
     * Reject a pending transaction: remove from pending.
     */
    suspend fun rejectTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        pendingDao.delete(pendingTransaction)
    }
    
    /**
     * Add a transaction to pending state (e.g. from SMS receiver).
     * Returns the inserted row ID.
     */
    suspend fun addPending(pendingTransaction: PendingTransaction): Long = withContext(Dispatchers.IO) {
        pendingDao.insert(pendingTransaction)
    }
}
