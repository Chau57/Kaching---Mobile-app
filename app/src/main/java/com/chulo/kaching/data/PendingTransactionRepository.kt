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
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
private data class RemotePendingTransaction(
    val id: Long? = null,
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val content: String,
    val category: String,
    val timestamp: Long,
    val source: String,
    @SerialName("raw_body") val rawBody: String? = null,
    @SerialName("is_expense") val isExpense: Boolean,
    @SerialName("detected_at") val detectedAt: Long
)

/**
 * Repository for managing pending transactions with Supabase sync.
 */
class PendingTransactionRepository(
    private val pendingDao: PendingTransactionDao,
    private val transactionRepository: TransactionRepository,
    private val authRepository: AuthRepository
) {
    private val supabase = SupabaseModule.client

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> userScopedFlow(provider: (String) -> Flow<T>, default: T): Flow<T> {
        return authRepository.sessionStatus.flatMapLatest { status ->
            when (status) {
                is io.github.jan.supabase.gotrue.SessionStatus.Authenticated -> {
                    authRepository.effectiveUserId?.let { provider(it) } ?: flowOf(default)
                }
                else -> flowOf(default)
            }
        }
    }

    suspend fun getAllPending(): List<PendingTransaction> = withContext(Dispatchers.IO) {
        authRepository.effectiveUserId?.let { pendingDao.getAllForUser(it) } ?: emptyList()
    }

    suspend fun getPendingCount(): Int = withContext(Dispatchers.IO) {
        authRepository.effectiveUserId?.let { pendingDao.getCountForUser(it) } ?: 0
    }

    fun getAllPendingFlow(): Flow<List<PendingTransaction>> = userScopedFlow(
        provider = { userId -> pendingDao.getAllFlowForUser(userId) },
        default = emptyList()
    )

    suspend fun getById(id: Int): PendingTransaction? = withContext(Dispatchers.IO) {
        pendingDao.getById(id)
    }

    suspend fun deleteById(id: Int) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        val pending = pendingDao.getById(id)
        if (pending?.userId == userId) {
            pendingDao.delete(pending)
        }
    }

    suspend fun approveTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        if (pendingTransaction.userId != userId) return@withContext

        transactionRepository.insert(pendingTransaction.toTransaction())
        pendingDao.delete(pendingTransaction)

        try {
            supabase.from("pending_transactions").delete {
                filter { eq("id", pendingTransaction.id.toLong()) }
            }
        } catch (e: Exception) {
            Log.e("PendingRepo", "Supabase delete failed: ${e.message}")
        }
    }

    suspend fun rejectTransaction(pendingTransaction: PendingTransaction) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        if (pendingTransaction.userId != userId) return@withContext

        pendingDao.delete(pendingTransaction)

        try {
            supabase.from("pending_transactions").delete {
                filter { eq("id", pendingTransaction.id.toLong()) }
            }
        } catch (e: Exception) {
            Log.e("PendingRepo", "Supabase delete failed: ${e.message}")
        }
    }
    
    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        pendingDao.deleteAllForUser(userId)

        try {
            supabase.from("pending_transactions").delete {
                filter { eq("user_id", userId) }
            }
        } catch (e: Exception) {
            Log.e("PendingRepo", "Supabase delete all failed: ${e.message}")
        }
    }
    
    /**
     * Add pending transaction from notification service.
     * Falls back to UserPreferences for userId when called from background.
     */
    suspend fun addPending(pendingTransaction: PendingTransaction, context: Context? = null): Long = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId
            ?: context?.let { UserPreferences.getUserId(it) }
            ?: return@withContext -1L

        val pendingWithUserId = pendingTransaction.copy(userId = userId)
        val localId = pendingDao.insert(pendingWithUserId)

        try {
            val remote = RemotePendingTransaction(
                id = localId,
                userId = userId,
                amount = pendingWithUserId.amount,
                content = pendingWithUserId.content,
                category = pendingWithUserId.category,
                timestamp = pendingWithUserId.timestamp,
                source = pendingWithUserId.source.name,
                rawBody = pendingWithUserId.rawBody,
                isExpense = pendingWithUserId.isExpense,
                detectedAt = pendingWithUserId.detectedAt
            )
            supabase.from("pending_transactions").upsert(remote)
        } catch (e: Exception) {
            Log.e("PendingRepo", "Supabase sync failed: ${e.message}")
        }

        localId
    }
}
