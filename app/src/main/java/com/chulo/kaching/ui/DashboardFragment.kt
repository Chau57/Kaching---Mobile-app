package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.adapters.TransactionGridAdapter
import com.chulo.kaching.databinding.FragmentDashboardBinding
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
