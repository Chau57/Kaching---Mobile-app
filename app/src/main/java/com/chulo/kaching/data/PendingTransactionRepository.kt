package com.chulo.kaching.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import com.chulo.kaching.util.UserPreferences

/**
 * Repository for managing pending transactions.
 * All operations are scoped to the current logged-in user.
 */
class PendingTransactionRepository(
    private val pendingDao: PendingTransactionDao,
    private val transactionRepository: TransactionRepository,
    private val authRepository: AuthRepository
) {

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> userScopedFlow(provider: (String) -> Flow<T>, default: T): Flow<T> {
        return authRepository.sessionStatus.flatMapLatest {
            val userId = authRepository.effectiveUserId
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
        val userId = authRepository.effectiveUserId ?: return@withContext emptyList()
        pendingDao.getAllForUser(userId)
    }

    /**
     * Get count of pending transactions for current user.
     */
    suspend fun getPendingCount(): Int = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext 0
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
     * Get a specific pending transaction by ID.
     */
    suspend fun getById(id: Int): PendingTransaction? = withContext(Dispatchers.IO) {
        pendingDao.getById(id)
    }

    /**
     * Delete a pending transaction by ID.
     * Ensures the transaction belongs to the current user.
     */
    suspend fun deleteById(id: Int) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        val pending = pendingDao.getById(id)
        if (pending != null && pending.userId == userId) {
            pendingDao.delete(pending)
        }
    }

    /**
     * Approve a pending transaction: move to main table and remove from pending.
     * Uses TransactionRepository to ensure proper sync to Supabase.
     */
    suspend fun approveTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        if (pendingTransaction.userId == userId) {
            val transaction = pendingTransaction.toTransaction()
            // Use TransactionRepository to insert - this will sync to Supabase
            transactionRepository.insert(transaction)
            pendingDao.delete(pendingTransaction)
        }
    }

    /**
     * Reject a pending transaction: remove from pending.
     */
    suspend fun rejectTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        if (pendingTransaction.userId == userId) {
            pendingDao.delete(pendingTransaction)
        }
    }
    
    /**
     * Reject ALL pending transactions for the current user.
     */
    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        pendingDao.deleteAllForUser(userId)
    }
    
    /**
     * Add a transaction to pending state (e.g. from SMS receiver).
     * Returns the inserted row ID.
     * Uses context fallback for userId when AuthRepository.currentUserId is null
     * (e.g., when called from background notification service).
     */
    suspend fun addPending(pendingTransaction: PendingTransaction, context: Context? = null): Long = withContext(Dispatchers.IO) {
        // Try authRepository first, fall back to UserPreferences for background services
        val userId = authRepository.currentUserId
            ?: context?.let { UserPreferences.getUserId(it) }
            ?: return@withContext -1L
        pendingDao.insert(pendingTransaction.copy(userId = userId))
    }
}
