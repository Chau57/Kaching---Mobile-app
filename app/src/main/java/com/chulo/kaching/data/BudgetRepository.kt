package com.chulo.kaching.data

import kotlinx.coroutines.flow.Flow

/**
 * Repository for Budget operations.
 */
class BudgetRepository(private val budgetDao: BudgetDao) {

    val allBudgets: Flow<List<Budget>> = budgetDao.getAllBudgets()

    fun getBudgetByCategory(categoryId: String): Flow<Budget?> {
        return budgetDao.getBudgetByCategory(categoryId)
    }

    suspend fun getBudgetByCategorySync(categoryId: String): Budget? {
        return budgetDao.getBudgetByCategorySync(categoryId)
    }

    suspend fun insertBudget(budget: Budget) {
        budgetDao.insertBudget(budget)
    }

    suspend fun updateBudget(budget: Budget) {
        budgetDao.updateBudget(budget)
    }

    suspend fun deleteBudget(budget: Budget) {
        budgetDao.deleteBudget(budget)
    }

    suspend fun deleteBudgetByCategory(categoryId: String) {
        budgetDao.deleteBudgetByCategory(categoryId)
    }

    suspend fun saveBudget(categoryId: String, amount: Long) {
        val budget = Budget(
            categoryId = categoryId,
            monthlyBudget = amount,
            updatedAt = System.currentTimeMillis()
        )
        budgetDao.insertBudget(budget)
    }
}

