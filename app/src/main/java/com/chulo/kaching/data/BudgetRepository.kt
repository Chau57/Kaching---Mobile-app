package com.chulo.kaching.data

import android.annotation.SuppressLint
import android.util.Log
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class RemoteBudget(
    val id: String,
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val category: String,
    @SerialName("month_year") val monthYear: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null
)

/**
 * Repository for Budget operations with Supabase sync.
 */
class BudgetRepository(
    private val budgetDao: BudgetDao,
    private val authRepository: AuthRepository
) {
    companion object {
        private const val TAG = "BudgetRepository"
    }
    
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

    val allBudgets: Flow<List<Budget>> = userScopedFlow(
        provider = { userId -> budgetDao.getAllBudgets(userId) },
        default = emptyList()
    )

    fun getBudgetsByMonth(monthYear: String = Budget.getCurrentMonthYear()): Flow<List<Budget>> = userScopedFlow(
        provider = { userId -> budgetDao.getBudgetsByMonth(userId, monthYear) },
        default = emptyList()
    )

    fun getBudgetByCategory(category: String, monthYear: String = Budget.getCurrentMonthYear()): Flow<Budget?> = userScopedFlow(
        provider = { userId -> budgetDao.getBudgetByCategory(category, userId, monthYear) },
        default = null
    )

    /** Get the dedicated Total Budget entry if user has set one */
    fun getTotalBudgetEntry(monthYear: String = Budget.getCurrentMonthYear()): Flow<Budget?> = userScopedFlow(
        provider = { userId -> budgetDao.getTotalBudgetEntry(userId, monthYear) },
        default = null
    )

    /** Get the sum of all category budgets (excluding Total Budget) */
    fun getSumOfCategoryBudgets(monthYear: String = Budget.getCurrentMonthYear()): Flow<Long?> = userScopedFlow(
        provider = { userId -> budgetDao.getSumOfCategoryBudgets(userId, monthYear) },
        default = null
    )

    /** Legacy - returns sum of all category budgets */
    fun getTotalBudget(monthYear: String = Budget.getCurrentMonthYear()): Flow<Long?> = userScopedFlow(
        provider = { userId -> budgetDao.getTotalBudget(userId, monthYear) },
        default = null
    )

    suspend fun getBudgetByCategorySync(category: String, monthYear: String = Budget.getCurrentMonthYear()): Budget? {
        val userId = authRepository.effectiveUserId ?: return null
        return budgetDao.getBudgetByCategorySync(category, userId, monthYear)
    }


    /**
     * Save or update a budget for a category in a specific month.
     * Syncs to Supabase automatically.
     */
    suspend fun saveBudget(category: String, amount: Long, monthYear: String = Budget.getCurrentMonthYear()): Boolean {
        val userId = authRepository.effectiveUserId ?: run {
            Log.e(TAG, "saveBudget failed: No effective user ID")
            return false
        }

        return withContext(Dispatchers.IO) {
            try {
                // Check if budget exists for this category/month
                val existingBudget = budgetDao.getBudgetByCategorySync(category, userId, monthYear)

                val budget = if (existingBudget != null) {
                    // Update existing budget
                    existingBudget.copy(
                        amount = amount,
                        updatedAt = System.currentTimeMillis(),
                        isSynced = false
                    )
                } else {
                    // Create new budget
                    Budget(
                        userId = userId,
                        amount = amount,
                        category = category,
                        monthYear = monthYear,
                        isSynced = false
                    )
                }

                // Save locally
                budgetDao.insertBudget(budget)
                Log.d(TAG, "Saved budget locally: $category = $amount for $monthYear")

                // Sync to Supabase
                syncBudgetToCloud(budget)

                true
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save budget", e)
                false
            }
        }
    }

    /**
     * Delete a budget for a category in a specific month.
     */
    suspend fun deleteBudget(category: String, monthYear: String = Budget.getCurrentMonthYear()) {
        val userId = authRepository.effectiveUserId ?: return

        withContext(Dispatchers.IO) {
            try {
                val existingBudget = budgetDao.getBudgetByCategorySync(category, userId, monthYear)
                if (existingBudget != null) {
                    // Delete from Supabase first
                    try {
                        supabase.from("budgets").delete {
                            filter { eq("id", existingBudget.id) }
                        }
                        Log.d(TAG, "Deleted budget from Supabase: ${existingBudget.id}")
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to delete budget from Supabase", e)
                    }

                    // Delete locally
                    budgetDao.deleteBudget(existingBudget)
                    Log.d(TAG, "Deleted budget locally: $category for $monthYear")
                }
                Unit // Ensure the block evaluates to Unit
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete budget", e)
            }
        }
    }

    // ==================== SYNC HELPERS ====================

    private suspend fun syncBudgetToCloud(budget: Budget) {
        try {
            val remoteBudget = RemoteBudget(
                id = budget.id,
                userId = budget.userId,
                amount = budget.amount,
                category = budget.category,
                monthYear = budget.monthYear
            )

            supabase.from("budgets").upsert(remoteBudget)

            // Mark as synced
            budgetDao.markAsSynced(budget.id)
            Log.d(TAG, "Synced budget to Supabase: ${budget.id}")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync budget to Supabase", e)
            // Will be synced later via SyncManager
        }
    }

    /**
     * Sync all unsynced budgets to Supabase.
     * Called by SyncManager periodically.
     */
    suspend fun syncUnsyncedBudgets() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext

        val unsyncedBudgets = budgetDao.getUnsyncedBudgets(userId)
        Log.d(TAG, "Found ${unsyncedBudgets.size} unsynced budgets")

        unsyncedBudgets.forEach { budget ->
            syncBudgetToCloud(budget)
        }
    }

    /**
     * Pull budgets from Supabase and merge with local data.
     */
    suspend fun pullBudgetsFromCloud() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext

        try {
            val remoteBudgets = supabase.from("budgets")
                .select {
                    filter { eq("user_id", userId) }
                }
                .decodeList<RemoteBudget>()

            Log.d(TAG, "Pulled ${remoteBudgets.size} budgets from Supabase")

            remoteBudgets.forEach { remote ->
                val existingLocal = budgetDao.getBudgetById(remote.id)

                if (existingLocal == null) {
                    // New from cloud, insert locally
                    val localBudget = Budget(
                        id = remote.id,
                        userId = remote.userId,
                        amount = remote.amount,
                        category = remote.category,
                        monthYear = remote.monthYear,
                        isSynced = true
                    )
                    budgetDao.insertBudget(localBudget)
                    Log.d(TAG, "Inserted budget from cloud: ${remote.id}")
                } else if (existingLocal.isSynced) {
                    // Update from cloud if local is already synced (cloud is source of truth)
                    budgetDao.insertBudget(existingLocal.copy(
                        amount = remote.amount,
                        isSynced = true
                    ))
                }
                // If local is not synced, keep local version (will be pushed on next sync)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to pull budgets from Supabase", e)
        }
    }

    /**
     * Full sync: Pull then push.
     */
    suspend fun fullSync() {
        pullBudgetsFromCloud()
        syncUnsyncedBudgets()
    }
}

