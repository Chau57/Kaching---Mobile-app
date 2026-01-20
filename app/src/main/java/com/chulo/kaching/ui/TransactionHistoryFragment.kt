package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.adapters.TransactionGridAdapter
import com.chulo.kaching.databinding.FragmentTransactionHistoryBinding
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class TransactionHistoryFragment : Fragment() {

    private var _binding: FragmentTransactionHistoryBinding? = null
    private val binding get() = _binding!!

    // Reuse DashboardViewModel to get transactions (assuming it fetches all)
    private val viewModel: DashboardViewModel by viewModels {
        DashboardViewModelFactory((requireActivity().application as KachingApplication).repository)
    }

    private lateinit var transactionAdapter: TransactionGridAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTransactionHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupRecyclerView()
        setupClickListeners()
        observeData()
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
            layoutManager = LinearLayoutManager(requireContext())
            adapter = transactionAdapter
        }
    }

    private fun setupClickListeners() {
        binding.btnBack.setOnClickListener {
            findNavController().popBackStack()
        }
    }

    private fun observeData() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allTransactions.collectLatest { transactions ->
                // Show ALL transactions
                transactionAdapter.submitList(transactions)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
