package com.chulo.kaching.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO for Budget operations.
 * All queries are scoped by userId for multi-user support.
 * Supports month_year filtering for monthly budget tracking.
 */
@Dao
interface BudgetDao {

    // ==================== READ OPERATIONS ====================

    @Query("SELECT * FROM budgets WHERE userId = :userId ORDER BY monthYear DESC, category ASC")
    fun getAllBudgets(userId: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE userId = :userId AND monthYear = :monthYear ORDER BY category ASC")
    fun getBudgetsByMonth(userId: String, monthYear: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE category = :category AND userId = :userId AND monthYear = :monthYear LIMIT 1")
    fun getBudgetByCategory(category: String, userId: String, monthYear: String): Flow<Budget?>

    @Query("SELECT * FROM budgets WHERE category = :category AND userId = :userId AND monthYear = :monthYear LIMIT 1")
    suspend fun getBudgetByCategorySync(category: String, userId: String, monthYear: String): Budget?

    @Query("SELECT * FROM budgets WHERE id = :id LIMIT 1")
    suspend fun getBudgetById(id: String): Budget?

    @Query("SELECT * FROM budgets WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedBudgets(userId: String): List<Budget>

    // ==================== WRITE OPERATIONS ====================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBudget(budget: Budget)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(budgets: List<Budget>)

    @Update
    suspend fun updateBudget(budget: Budget)

    @Query("UPDATE budgets SET isSynced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: String)

    @Delete
    suspend fun deleteBudget(budget: Budget)

    @Query("DELETE FROM budgets WHERE category = :category AND userId = :userId AND monthYear = :monthYear")
    suspend fun deleteBudgetByCategory(category: String, userId: String, monthYear: String)

    @Query("DELETE FROM budgets WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()

    // ==================== ANALYTICS ====================

    @Query("""
        SELECT category, SUM(amount) as totalBudget 
        FROM budgets 
        WHERE userId = :userId AND monthYear = :monthYear AND category != '_total_budget_'
        GROUP BY category
    """)
    fun getBudgetTotals(userId: String, monthYear: String): Flow<List<BudgetCategoryTotal>>

    /** Sum of all category budgets (excluding the dedicated Total Budget) */
    @Query("SELECT SUM(amount) FROM budgets WHERE userId = :userId AND monthYear = :monthYear AND category != '_total_budget_'")
    fun getSumOfCategoryBudgets(userId: String, monthYear: String): Flow<Long?>

    /** Get the dedicated Total Budget if set */
    @Query("SELECT * FROM budgets WHERE userId = :userId AND monthYear = :monthYear AND category = '_total_budget_' LIMIT 1")
    fun getTotalBudgetEntry(userId: String, monthYear: String): Flow<Budget?>

    /** Legacy - kept for compatibility, returns sum of all category budgets */
    @Query("SELECT SUM(amount) FROM budgets WHERE userId = :userId AND monthYear = :monthYear AND category != '_total_budget_'")
    fun getTotalBudget(userId: String, monthYear: String): Flow<Long?>
}

/**
 * Data class for budget category totals
 */
data class BudgetCategoryTotal(
    val category: String,
    val totalBudget: Long
)

