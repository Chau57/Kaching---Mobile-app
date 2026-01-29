package com.chulo.kaching.compose_demo

import androidx.compose.ui.graphics.Color
import com.chulo.kaching.R

/**
 * CategoryHelper - Centralized category mapping for consistent display
 * across AddExpenseScreen, DashboardScreen, and AnalyticsScreen
 */

data class CategoryInfo(
    val id: String,
    val name: String,
    val emoji: String,
    val iconResId: Int,
    val color: Color
)

// Complete category mapping (English)
val allCategories = mapOf(
    // Daily Expenses
    "supermarket" to CategoryInfo("supermarket", "Supermarket", "🛒", R.drawable.ic_cat_supermarket, Color(0xFFFF7043)),
    "dining" to CategoryInfo("dining", "Dining", "🍽️", R.drawable.ic_cat_dining, Color(0xFF4CAF50)),
    "transport" to CategoryInfo("transport", "Transport", "🚗", R.drawable.ic_cat_car, Color(0xFF42A5F5)),
    
    // Incidental Expenses
    "education" to CategoryInfo("education", "Education", "🎓", R.drawable.ic_cat_graduation, Color(0xFF5C6BC0)),
    "shopping" to CategoryInfo("shopping", "Shopping", "🛍️", R.drawable.ic_cat_bag, Color(0xFFEC407A)),
    "entertainment" to CategoryInfo("entertainment", "Entertainment", "🎬", R.drawable.ic_cat_movie, Color(0xFFAB47BC)),
    "beauty" to CategoryInfo("beauty", "Beauty", "💄", R.drawable.ic_cat_beautify, Color(0xFFF48FB1)),
    "health" to CategoryInfo("health", "Health", "❤️", R.drawable.ic_cat_heart, Color(0xFFEF5350)),
    "charity" to CategoryInfo("charity", "Charity", "🤝", R.drawable.ic_cat_charity, Color(0xFF26A69A)),
    
    // Fixed Expenses
    "bills" to CategoryInfo("bills", "Bills", "📄", R.drawable.ic_cat_receipt, Color(0xFF78909C)),
    "housing" to CategoryInfo("housing", "Housing", "🏠", R.drawable.ic_cat_house, Color(0xFF8D6E63)),
    "family" to CategoryInfo("family", "Family", "👥", R.drawable.ic_cat_people, Color(0xFFFF8A65)),
    
    // Investment & Savings
    "invest" to CategoryInfo("invest", "Invest", "📈", R.drawable.ic_cat_invest, Color(0xFF66BB6A)),
    "study" to CategoryInfo("study", "Study", "📚", R.drawable.ic_cat_book, Color(0xFF29B6F6)),
    
    // Income
    "salary" to CategoryInfo("salary", "Salary", "💼", R.drawable.ic_cat_salary, Color(0xFF9575CD)),
    "bonus" to CategoryInfo("bonus", "Bonus", "🪙", R.drawable.ic_cat_bonus, Color(0xFFFFD54F)),
    "business" to CategoryInfo("business", "Business", "📊", R.drawable.ic_cat_chart, Color(0xFF4CAF50)),
    "profit" to CategoryInfo("profit", "Profit", "🌱", R.drawable.ic_cat_profit, Color(0xFF66BB6A)),
    "debt_collect" to CategoryInfo("debt_collect", "Debt", "💳", R.drawable.ic_cat_debt, Color(0xFFF48FB1)),
    "subsidy" to CategoryInfo("subsidy", "Subsidy", "💵", R.drawable.ic_cat_subsidy, Color(0xFF4DB6AC)),
    "investment_income" to CategoryInfo("investment_income", "Invest", "📈", R.drawable.ic_cat_invest, Color(0xFF26A69A)),
    
    // Undefined - for uncategorized transactions
    "undefined" to CategoryInfo("undefined", "Undefined", "❓", R.drawable.ic_cat_undefined, Color(0xFF9E9E9E)),
    // Other - opens interface containing all specific categories
    "other" to CategoryInfo("other", "Other", "📁", R.drawable.ic_cat_other, Color(0xFF607D8B)),
    // Balance Adjustment
    "balance_adjustment" to CategoryInfo("balance_adjustment", "Balance Adjustment", "⚖️", R.drawable.ic_cat_balance_adjustment, Color(0xFF6200EA))
)

// Default category for unknown IDs
val defaultCategory = CategoryInfo("undefined", "Undefined", "❓", R.drawable.ic_cat_undefined, Color(0xFF9E9E9E))

/**
 * Get category info by ID
 */
fun getCategoryById(categoryId: String): CategoryInfo {
    return allCategories[categoryId.lowercase()] ?: defaultCategory
}

/**
 * Get emoji for a category
 */
fun getCategoryEmoji(categoryId: String): String {
    return getCategoryById(categoryId).emoji
}

/**
 * Get color for a category
 */
fun getCategoryColor(categoryId: String): Color {
    return getCategoryById(categoryId).color
}

/**
 * Get icon resource ID for a category
 */
fun getCategoryIconRes(categoryId: String): Int {
    return getCategoryById(categoryId).iconResId
}

/**
 * Get display name for a category
 */
fun getCategoryName(categoryId: String): String {
    return getCategoryById(categoryId).name
}
