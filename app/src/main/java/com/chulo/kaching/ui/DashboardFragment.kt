package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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
import com.chulo.kaching.util.NotificationPermissionHelper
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
        // Check for notification permissions
        checkNotificationPermission()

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
    
    /**
     * Check and prompt for notification permission if not granted.
     */
    private fun checkNotificationPermission() {
        val prefs = requireContext().getSharedPreferences("kaching_prefs", android.content.Context.MODE_PRIVATE)
        val hasAsked = prefs.getBoolean("notification_permission_asked", false)

        if (!hasAsked && !NotificationPermissionHelper.isNotificationListenerEnabled(requireContext())) {
            // Show permission prompt on first launch
            AlertDialog.Builder(requireContext())
                .setTitle("🔔 Theo dõi chi tiêu tự động")
                .setMessage("""
                    Chào mừng bạn đến với Kaching!
                    
                    Để tự động ghi nhận chi tiêu từ thông báo ngân hàng (VietinBank, VCB, Momo...), bạn cần cấp quyền đọc thông báo.
                    
                    Bạn có muốn bật tính năng này không?
                """.trimIndent())
                .setPositiveButton("Bật ngay") { _, _ ->
                    NotificationPermissionHelper.openNotificationListenerSettings(requireContext())
                    Toast.makeText(requireContext(), "Tìm và bật 'Kaching' trong danh sách", Toast.LENGTH_LONG).show()
                }
                .setNegativeButton("Để sau") { _, _ ->
                    Toast.makeText(requireContext(), "Bạn có thể bật sau trong Settings → Bank Notifications", Toast.LENGTH_LONG).show()
                }
                .setOnDismissListener {
                    prefs.edit().putBoolean("notification_permission_asked", true).apply()
                }
                .show()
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
