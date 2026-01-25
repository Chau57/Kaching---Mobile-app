package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.* // Import all Compose components and Colors
import com.chulo.kaching.data.Transaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Dashboard Fragment - Migrated to Jetpack Compose.
 */
class DashboardFragment : Fragment() {
    
    private val viewModel: DashboardViewModel by viewModels {
        DashboardViewModelFactory((requireActivity().application as KachingApplication).repository)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return ComposeView(requireContext()).apply {
            // Set composition strategy to dispose when view is destroyed
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            
            setContent {
                KachingComposeTheme {
                    // Collect State from ViewModel
                    val balance by viewModel.totalBalance.collectAsState()
                    val spending by viewModel.monthlySpending.collectAsState()
                    // Assuming income is totalBalance + spending for now as we don't have separate income flow in VM yet, 
                    // or just use 0 if not available.
                    // Ideally VM should provide income too. For now let's derive or use placeholders if needed.
                    val income = balance + spending // Rough estimation: Income = Current Balance + Spent Amount (assuming starting 0)
                    
                    val recentTransactions by viewModel.recentTransactions.collectAsState()
                    
                    // Map Domain transactions to UI transactions
                    val uiTransactions = recentTransactions.map { it.toDashboardTransaction() }
                    
                    DashboardScreen(
                        balance = balance,
                        income = income, // Passed calculated income
                        expense = spending,
                        transactions = uiTransactions,
                        onSeeAllClick = {
                            findNavController().navigate(com.chulo.kaching.R.id.transactionHistoryFragment)
                        },
                        onTransactionClick = { transaction ->
                            val intent = android.content.Intent(requireContext(), AddExpenseActivity::class.java).apply {
                                putExtra(AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id)
                                putExtra(AddExpenseActivity.EXTRA_AMOUNT, transaction.rawAmount) // Use rawAmount
                                putExtra(AddExpenseActivity.EXTRA_NOTE, transaction.content)
                                putExtra(AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                                putExtra(AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                                putExtra(AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
                            }
                            startActivity(intent)
                        }
                    )
                }
            }
        }
    }
    
    // Extension function to map Domain Transaction to UI DashboardTransaction
    private fun Transaction.toDashboardTransaction(): DashboardTransaction {
        val formatter = java.text.DecimalFormat("#,###")
        val amountStr = "${formatter.format(this.amount)}đ"
        
        val dateParams = SimpleDateFormat("dd MMM hh:mm a", Locale.getDefault()).format(Date(this.timestamp))
        
        // Simple category emoji mapper
        val (emoji, color) = when(this.category.lowercase()) {
            "food", "dining" -> "🍔" to Peach
            "transport" -> "🚕" to Mint
            "shopping" -> "🛍️" to CoralPink
            "entertainment" -> "🎬" to Lavender
            "bills" -> "🧾" to TextSecondary
            "salary", "income" -> "💰" to LegacyIncome
            else -> "📝" to PeachLight
        }
        
        return DashboardTransaction(
            id = this.id,
            title = this.content,
            amount = amountStr,
            rawAmount = this.amount, // Pass raw amount
            date = dateParams,
            emoji = emoji,
            color = color,
            isExpense = this.isExpense,
            content = this.content,
            category = this.category,
            timestamp = this.timestamp
        )
    }
}
