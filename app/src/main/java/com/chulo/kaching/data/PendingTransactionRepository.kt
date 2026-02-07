package com.chulo.kaching.data

import android.content.Context
import android.util.Log
import io.github.jan.supabase.postgrest.from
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
 * Syncs with Supabase for cross-device persistence.
 */
class PendingTransactionRepository(
    private val pendingDao: PendingTransactionDao,
    private val transactionRepository: TransactionRepository,
    private val authRepository: AuthRepository
) {
    private val supabase = SupabaseModule.client
    private val TAG = "PendingTxRepo"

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
     * Get the latest detectedAt timestamp among pending transactions for current user.
     * Returns 0 if user is not logged in or no pending exists.
     */
    suspend fun getLatestDetectedAt(): Long = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext 0L
        pendingDao.getLatestDetectedAtForUser(userId) ?: 0L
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
            // Delete from Supabase first
            if (pending.remoteId != null) {
                try {
                    supabase.from("pending_transactions").delete {
                        filter { eq("id", pending.remoteId) }
                    }
                    Log.d(TAG, "Deleted pending from Supabase: ${pending.remoteId}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to delete pending from Supabase", e)
                }
            }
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
            
            // Delete from Supabase pending_transactions table
            if (pendingTransaction.remoteId != null) {
                try {
                    supabase.from("pending_transactions").delete {
                        filter { eq("id", pendingTransaction.remoteId) }
                    }
                    Log.d(TAG, "Deleted approved pending from Supabase: ${pendingTransaction.remoteId}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to delete approved pending from Supabase", e)
                }
            }
            
            pendingDao.delete(pendingTransaction)
        }
    }

    /**
     * Reject a pending transaction: remove from pending.
     */
    suspend fun rejectTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        if (pendingTransaction.userId == userId) {
            // Delete from Supabase first
            if (pendingTransaction.remoteId != null) {
                try {
                    supabase.from("pending_transactions").delete {
                        filter { eq("id", pendingTransaction.remoteId) }
                    }
                    Log.d(TAG, "Deleted rejected pending from Supabase: ${pendingTransaction.remoteId}")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to delete rejected pending from Supabase", e)
                }
            }
            pendingDao.delete(pendingTransaction)
        }
    }
    
    /**
     * Reject ALL pending transactions for the current user.
     */
    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        
        // Delete all from Supabase first
        try {
            supabase.from("pending_transactions").delete {
                filter { eq("user_id", userId) }
            }
            Log.d(TAG, "Deleted all pending from Supabase for user: $userId")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete all pending from Supabase", e)
        }
        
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
        
        val now = System.currentTimeMillis()
        val pendingWithSync = pendingTransaction.copy(
            userId = userId,
            updatedAt = now
        )
        
        // Insert locally first
        val localId = pendingDao.insert(pendingWithSync)
        Log.d(TAG, "Saved pending to local DB with id=$localId")
        
        // Sync to Supabase
        try {
            val remote = SyncRemotePendingTransaction(
                id = null,
                userId = userId,
                amount = pendingWithSync.amount,
                content = pendingWithSync.content,
                category = pendingWithSync.category,
                timestamp = pendingWithSync.timestamp,
                source = pendingWithSync.source.name,
                rawBody = pendingWithSync.rawBody,
                isExpense = pendingWithSync.isExpense,
                detectedAt = pendingWithSync.detectedAt,
                updatedAt = now
            )
            
            Log.d(TAG, "Pushing pending to Supabase...")
            val result = supabase.from("pending_transactions").insert(remote) {
                select()
            }.decodeSingleOrNull<SyncRemotePendingTransaction>()
            
            if (result?.id != null) {
                // Update local record with remote ID
                pendingDao.update(pendingWithSync.copy(
                    id = localId.toInt(),
                    remoteId = result.id,
                    isSynced = true
                ))
                Log.d(TAG, "Updated local pending with remoteId=${result.id}")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync pending to Supabase", e)
            // Mark as unsynced for later retry
            pendingDao.update(pendingWithSync.copy(
                id = localId.toInt(),
                isSynced = false
            ))
        }
        
        localId
    }
    
    /**
     * Sync unsynced pending transactions to Supabase.
     */
    suspend fun syncUnsyncedToSupabase() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        val unsynced = pendingDao.getUnsyncedForUser(userId)
        
        Log.d(TAG, "Syncing ${unsynced.size} unsynced pending transactions")
        
        for (pending in unsynced) {
            try {
                val remote = SyncRemotePendingTransaction(
                    id = pending.remoteId,
                    userId = userId,
                    amount = pending.amount,
                    content = pending.content,
                    category = pending.category,
                    timestamp = pending.timestamp,
                    source = pending.source.name,
                    rawBody = pending.rawBody,
                    isExpense = pending.isExpense,
                    detectedAt = pending.detectedAt,
                    updatedAt = pending.updatedAt
                )
                
                val result = supabase.from("pending_transactions").insert(remote) {
                    select()
                }.decodeSingleOrNull<SyncRemotePendingTransaction>()
                
                if (result?.id != null) {
                    pendingDao.update(pending.copy(
                        remoteId = result.id,
                        isSynced = true
                    ))
                    Log.d(TAG, "Synced pending ${pending.id} to Supabase with remoteId=${result.id}")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync pending ${pending.id} to Supabase", e)
            }
        }
    }
    
    /**
     * Pull pending transactions from Supabase and merge with local.
     */
    suspend fun pullFromSupabase() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        
        try {
            val remotePending = supabase.from("pending_transactions")
                .select {
                    filter { eq("user_id", userId) }
                }
                .decodeList<SyncRemotePendingTransaction>()
            
            Log.d(TAG, "Pulled ${remotePending.size} pending from Supabase")
            
            for (remote in remotePending) {
                val existing = pendingDao.getByRemoteId(remote.id!!, userId)
                
                if (existing == null) {
                    // New pending from remote - insert locally
                    val local = PendingTransaction(
                        amount = remote.amount,
                        content = remote.content,
                        category = remote.category,
                        timestamp = remote.timestamp,
                        source = try { TransactionSource.valueOf(remote.source) } catch (e: Exception) { TransactionSource.MANUAL },
                        rawBody = remote.rawBody,
                        isExpense = remote.isExpense,
                        userId = userId,
                        detectedAt = remote.detectedAt,
                        remoteId = remote.id,
                        isSynced = true,
                        updatedAt = remote.updatedAt
                    )
                    pendingDao.insert(local)
                    Log.d(TAG, "Inserted pending from Supabase: ${remote.id}")
                } else if (remote.updatedAt > existing.updatedAt) {
                    // Remote is newer - update local
                    val updated = existing.copy(
                        amount = remote.amount,
                        content = remote.content,
                        category = remote.category,
                        timestamp = remote.timestamp,
                        source = try { TransactionSource.valueOf(remote.source) } catch (e: Exception) { TransactionSource.MANUAL },
                        rawBody = remote.rawBody,
                        isExpense = remote.isExpense,
                        detectedAt = remote.detectedAt,
                        updatedAt = remote.updatedAt,
                        isSynced = true
                    )
                    pendingDao.update(updated)
                    Log.d(TAG, "Updated pending from Supabase: ${remote.id}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pull pending from Supabase", e)
        }
    }
}
