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
                                iconResId = 0, // Unused
                                walletType = tx.walletType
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
                    onSeeAllExpenses = {
                        // TODO: Navigate to full expense list
                    },
                    onSeeAllIncome = {
                        // TODO: Navigate to full income list
                    },
                    onTransactionClick = { transaction ->
                        // TODO: Open edit screen
                    }
                )
            }
        }
    }

    // Local getCategoryIconResId removed - Shared component handles this using CategoryHelper
}
