package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Entity representing a category budget.
 * Stores the monthly budget amount for each category.
 */
@Entity(tableName = "budgets")
data class Budget(
    @PrimaryKey
    val categoryId: String,
    val monthlyBudget: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

