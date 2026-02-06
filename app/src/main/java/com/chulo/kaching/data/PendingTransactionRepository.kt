package com.chulo.kaching.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext

/**
 * Repository for managing pending transactions.
 * All operations are scoped to the current logged-in user.
 */
class PendingTransactionRepository(
    private val pendingDao: PendingTransactionDao,
    private val transactionDao: TransactionDao,
    private val authRepository: AuthRepository
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> userScopedFlow(provider: (String) -> Flow<T>, default: T): Flow<T> {
        return authRepository.sessionStatus.flatMapLatest {
            val userId = authRepository.currentUserId
            if (userId != null) {
                provider(userId)
            } else {
                flowOf(default)
            }
        }
    }

    /**
     * Get all pending transactions for current user.
     */
    suspend fun getAllPending(): List<PendingTransaction> = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext emptyList()
        pendingDao.getAllForUser(userId)
    }

    /**
     * Get count of pending transactions for current user.
     */
    suspend fun getPendingCount(): Int = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext 0
        pendingDao.getCountForUser(userId)
    }

    /**
     * Get all pending transactions as Flow for current user.
     */
    fun getAllPendingFlow(): Flow<List<PendingTransaction>> = userScopedFlow(
        provider = { userId -> pendingDao.getAllFlowForUser(userId) },
        default = emptyList()
    )

    /**
     * Approve a pending transaction: move to main table and remove from pending.
     */
    suspend fun approveTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        if (pendingTransaction.userId == userId) {
            val transaction = pendingTransaction.toTransaction()
            transactionDao.insert(transaction)
            pendingDao.delete(pendingTransaction)
        }
    }

    /**
     * Reject a pending transaction: remove from pending.
     */
    suspend fun rejectTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        if (pendingTransaction.userId == userId) {
            pendingDao.delete(pendingTransaction)
        }
    }
    
    /**
     * Add a transaction to pending state (e.g. from SMS receiver).
     * Returns the inserted row ID.
     */
    suspend fun addPending(pendingTransaction: PendingTransaction): Long = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext -1L
        pendingDao.insert(pendingTransaction.copy(userId = userId))
    }
}
