package com.chulo.kaching.compose_demo

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Activity to display All Transactions screen.
 */
class AllTransactionsActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as KachingApplication
        val repository = app.repository

        setContent {
            var expenses by remember { mutableStateOf<List<TransactionDisplay>>(emptyList()) }
            var incomes by remember { mutableStateOf<List<TransactionDisplay>>(emptyList()) }
            var totalEarnings by remember { mutableStateOf(0L) }

            // Load transactions
            LaunchedEffect(Unit) {
                repository.allTransactions.collectLatest { transactions ->
                    val expenseList = transactions
                        .filter { it.isExpense }
                        .sortedByDescending { it.timestamp }
                        .map { tx ->
                            TransactionDisplay(
                                id = tx.id.toLong(),
                                name = tx.content.ifBlank { tx.category },
                                category = tx.category,
                                amount = tx.amount,
                                isExpense = true,
                                timestamp = tx.timestamp,
                                iconResId = getCategoryIconResId(tx.category)
                            )
                        }

                    val incomeList = transactions
                        .filter { !it.isExpense }
                        .sortedByDescending { it.timestamp }
                        .map { tx ->
                            TransactionDisplay(
                                id = tx.id.toLong(),
                                name = tx.content.ifBlank { tx.category },
                                category = tx.category,
                                amount = tx.amount,
                                isExpense = false,
                                timestamp = tx.timestamp,
                                iconResId = getCategoryIconResId(tx.category)
                            )
                        }

                    expenses = expenseList
                    incomes = incomeList

                    // Calculate total earnings (income - expenses)
                    val totalIncome = incomeList.sumOf { it.amount }
                    val totalExpense = expenseList.sumOf { it.amount }
                    totalEarnings = totalIncome - totalExpense
                }
            }

            KachingComposeTheme {
                AllTransactionsScreen(
                    expenses = expenses,
                    incomes = incomes,
                    totalEarnings = totalEarnings,
                    onBack = { finish() },
                    onTransactionClick = { transaction ->
                        val intent = android.content.Intent(this@AllTransactionsActivity, com.chulo.kaching.ui.AddExpenseActivity::class.java).apply {
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id.toInt())
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_AMOUNT, transaction.amount)
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_NOTE, transaction.name) // name acts as note/content here
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                            putExtra(com.chulo.kaching.ui.AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
                        }
                        startActivity(intent)
                    }
                )
            }
        }
    }

    private fun getCategoryIconResId(category: String): Int {
        return when (category.lowercase()) {
            "dining", "food", "food & dining" -> R.drawable.ic_cat_dining
            "shopping" -> R.drawable.ic_cat_bag
            "transport", "transportation" -> R.drawable.ic_cat_car
            "bills", "bills & utilities" -> R.drawable.ic_cat_receipt
            "entertainment" -> R.drawable.ic_cat_movie
            "health", "healthcare" -> R.drawable.ic_cat_heart
            "education" -> R.drawable.ic_cat_graduation
            "family" -> R.drawable.ic_cat_people
            "beauty" -> R.drawable.ic_cat_beautify
            "housing" -> R.drawable.ic_cat_house
            "salary" -> R.drawable.ic_cat_salary
            "bonus" -> R.drawable.ic_cat_bonus
            "business" -> R.drawable.ic_cat_chart
            "invest", "investment" -> R.drawable.ic_cat_invest
            "charity" -> R.drawable.ic_cat_charity
            "supermarket" -> R.drawable.ic_cat_supermarket
            else -> R.drawable.ic_cat_grid
        }
    }
}
