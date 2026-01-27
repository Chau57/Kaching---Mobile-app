package com.chulo.kaching.compose_demo

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.*
import com.chulo.kaching.KachingApplication
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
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
                                id = tx.id.toInt(),
                                name = tx.content.ifBlank { tx.category },
                                category = tx.category,
                                amount = tx.amount,
                                isExpense = true,
                                timestamp = tx.timestamp,
                                iconResId = 0, // Unused
                                walletType = tx.walletType
                            )
                        }

                    val incomeList = transactions
                        .filter { !it.isExpense }
                        .sortedByDescending { it.timestamp }
                        .map { tx ->
                            TransactionDisplay(
                                id = tx.id.toInt(),
                                name = tx.content.ifBlank { tx.category },
                                category = tx.category,
                                amount = tx.amount,
                                isExpense = false,
                                timestamp = tx.timestamp,
                                iconResId = 0, // Unused
                                walletType = tx.walletType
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
                    },
                    onTransactionDelete = { transaction ->
                        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            try {
                                repository.deleteById(transaction.id)
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                     Toast.makeText(this@AllTransactionsActivity, "Deleted: ${transaction.name}", Toast.LENGTH_SHORT).show()
                                }
                            } catch (e: Exception) {
                                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                     Toast.makeText(this@AllTransactionsActivity, "Error deleting: ${e.message}", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                )
            }
        }
    }

    // Local getCategoryIconResId removed - Shared component handles this using CategoryHelper
}
