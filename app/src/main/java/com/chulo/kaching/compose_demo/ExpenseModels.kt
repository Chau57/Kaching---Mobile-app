package com.chulo.kaching.compose_demo

import androidx.compose.ui.graphics.Color
import com.chulo.kaching.R
import com.chulo.kaching.data.WalletType

/**
 * Data class representing a category item in UI.
 */
data class CategoryItem(
    val id: String,
    val name: String,
    val iconResId: Int,
    val iconEmoji: String? = null,
    val color: Color = Color.LightGray
)

// ========== EXPENSE CATEGORIES ==========
// Group 1: Daily
val dailyExpenseCategories = listOf(
    CategoryItem("supermarket", "Supermarket", R.drawable.ic_cat_supermarket, color = Color(0xFFFF7043)),
    CategoryItem("dining", "Dining", R.drawable.ic_cat_dining, color = Color(0xFF4CAF50)),
    CategoryItem("transport", "Transport", R.drawable.ic_cat_car, color = Color(0xFF42A5F5)),
)

// Group 2: Incidental
val incidentalCategories = listOf(
    CategoryItem("education", "Education", R.drawable.ic_cat_graduation, color = Color(0xFF5C6BC0)),
    CategoryItem("shopping", "Shopping", R.drawable.ic_cat_bag, color = Color(0xFFEC407A)),
    CategoryItem("entertainment", "Entertainment", R.drawable.ic_cat_movie, color = Color(0xFFAB47BC)),
    CategoryItem("beauty", "Beauty", R.drawable.ic_cat_beautify, color = Color(0xFFF48FB1)),
    CategoryItem("health", "Health", R.drawable.ic_cat_heart, color = Color(0xFFEF5350)),
    CategoryItem("charity", "Charity", R.drawable.ic_cat_charity, color = Color(0xFF26A69A)),
)

// Group 3: Fixed
val fixedCategories = listOf(
    CategoryItem("bills", "Bills", R.drawable.ic_cat_receipt, color = Color(0xFF78909C)),
    CategoryItem("housing", "Housing", R.drawable.ic_cat_house, color = Color(0xFF8D6E63)),
    CategoryItem("family", "Family", R.drawable.ic_cat_people, color = Color(0xFFFF8A65)),
)

// Group 4: Investment
val investmentCategories = listOf(
    CategoryItem("invest", "Invest", R.drawable.ic_cat_invest, color = Color(0xFF66BB6A)),
    CategoryItem("study", "Study", R.drawable.ic_cat_book, color = Color(0xFF29B6F6)),
)

// All expense categories
val expenseCategories = dailyExpenseCategories + incidentalCategories + fixedCategories + investmentCategories +
    listOf(
        CategoryItem("undefined", "Undefined", R.drawable.ic_cat_undefined, color = Color(0xFF9E9E9E))
    )

// Keep old constant name for compatibility
val defaultCategories = expenseCategories

// Standalone Category for Balance Adjustment (Not in lists)
val BalanceAdjustmentCategory = CategoryItem("balance_adjustment", "Balance Adjustment", R.drawable.ic_cat_balance_adjustment, color = Color(0xFF6200EA))

// ========== INCOME CATEGORIES ==========
val incomeCategories = listOf(
    CategoryItem("debt_collect", "Debt", R.drawable.ic_cat_debt, color = Color(0xFFF48FB1)),
    CategoryItem("business", "Business", R.drawable.ic_cat_chart, color = Color(0xFF4CAF50)),
    CategoryItem("profit", "Profit", R.drawable.ic_cat_profit, color = Color(0xFF66BB6A)),
    CategoryItem("bonus", "Bonus", R.drawable.ic_cat_bonus, color = Color(0xFFFFD54F)),
    CategoryItem("subsidy", "Subsidy", R.drawable.ic_cat_subsidy, color = Color(0xFF4DB6AC)),
    CategoryItem("salary", "Salary", R.drawable.ic_cat_salary, color = Color(0xFF9575CD)),
    CategoryItem("investment_income", "Invest", R.drawable.ic_cat_invest, color = Color(0xFF26A69A)),
    CategoryItem("undefined", "Undefined", R.drawable.ic_cat_undefined, color = Color(0xFF9E9E9E)),
)

data class EditTransactionData(
    val id: Long = 0,
    val amount: Long = 0,
    val note: String = "",
    val categoryId: String = "food",
    val isExpense: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    val walletType: WalletType = WalletType.CASH
)

data class AIClassificationResult(
    val category: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val confidence: Float = 0f,
    val source: String = "",
    val isConfident: Boolean = false
)
