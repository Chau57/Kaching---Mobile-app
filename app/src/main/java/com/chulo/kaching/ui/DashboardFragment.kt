package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.adapters.TransactionGridAdapter
import com.chulo.kaching.databinding.FragmentDashboardBinding
import com.chulo.kaching.util.NotificationPermissionHelper
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale
import androidx.navigation.fragment.findNavController

/**
 * Dashboard Fragment - Home screen showing balance, spending, and recent transactions.
 */
class DashboardFragment : Fragment() {
    
    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: DashboardViewModel by viewModels {
        DashboardViewModelFactory((requireActivity().application as KachingApplication).repository)
    }
    
    private lateinit var transactionAdapter: TransactionGridAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        observeData()
        setupClickListeners()
        checkNotificationPermission()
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
    
    private fun setupRecyclerView() {
        transactionAdapter = TransactionGridAdapter { transaction ->
            // Open AddExpenseActivity in Edit Mode
            val intent = android.content.Intent(requireContext(), AddExpenseActivity::class.java).apply {
                putExtra(AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id)
                putExtra(AddExpenseActivity.EXTRA_AMOUNT, transaction.amount)
                putExtra(AddExpenseActivity.EXTRA_NOTE, transaction.content)
                putExtra(AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                putExtra(AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                putExtra(AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
            }
            startActivity(intent)
        }
        binding.rvTransactions.apply {
            layoutManager = androidx.recyclerview.widget.LinearLayoutManager(requireContext())
            adapter = transactionAdapter
        }
    }
    
    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.totalBalance.collectLatest { balance ->
                binding.tvBalance.text = formatCurrency(balance)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.monthlySpending.collectLatest { spending ->
                binding.tvSpending.text = formatCurrency(spending)
            }
        }
        
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.recentTransactions.collectLatest { transactions ->
                transactionAdapter.submitList(transactions.take(4))
            }
        }
    }
    


    private fun setupClickListeners() {
        binding.btnSeeAll.setOnClickListener {
            // Navigate to all transactions
            findNavController().navigate(com.chulo.kaching.R.id.transactionHistoryFragment)
        }
    }
    
    private fun formatCurrency(amount: Long): String {
        val format = java.text.DecimalFormat("#,###")
        return "${format.format(amount)}đ"
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
