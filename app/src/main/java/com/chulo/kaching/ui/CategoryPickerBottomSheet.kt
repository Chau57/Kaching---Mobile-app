package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.GridLayoutManager
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.databinding.FragmentCategoryPickerBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * Category Picker BottomSheet.
 * Displays a grid of emoji categories for selection.
 */
class CategoryPickerBottomSheet : BottomSheetDialogFragment() {
    
    private var _binding: FragmentCategoryPickerBinding? = null
    private val binding get() = _binding!!
    
    private var onCategorySelected: ((CategoryGridAdapter.Category) -> Unit)? = null
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCategoryPickerBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupClickListeners()
    }
    
    private fun setupRecyclerView() {
        val isExpense = arguments?.getBoolean(ARG_IS_EXPENSE, true) ?: true
        
        // Build Grouped Data
        val items = mutableListOf<CategoryGridAdapter.ListItem>()
        
        if (isExpense) {
            // Group 1: Daily Expenses - Orange
            items.add(CategoryGridAdapter.ListItem.Section(
                "Daily Expenses", 
                android.graphics.Color.parseColor("#FFF3E0"), // Light Orange background
                listOf("supermarket", "dining", "transport").map { getCategory(it) }
            ))
            
            // Group 2: Incidental Expenses - Yellow
            items.add(CategoryGridAdapter.ListItem.Section(
                "Incidental Expenses", 
                android.graphics.Color.parseColor("#FFFDE7"), // Light Yellow background
                listOf("shopping", "entertainment", "beauty", "health", "charity").map { getCategory(it) }
            ))
            
            // Group 3: Fixed Expenses - Dark Blue text, Light Blue background
            items.add(CategoryGridAdapter.ListItem.Section(
                "Fixed Expenses", 
                android.graphics.Color.parseColor("#E3F2FD"), // Light Blue background
                listOf("bills", "housing", "family").map { getCategory(it) }
            ))
            
            // Group 4: Investment - Green
            items.add(CategoryGridAdapter.ListItem.Section(
                "Investment", 
                android.graphics.Color.parseColor("#E8F5E9"), // Light Green background
                listOf("invest", "study").map { getCategory(it) }
            ))
            
        } else {
            // INCOME CATEGORIES
            items.add(CategoryGridAdapter.ListItem.Section(
                "Income Sources", 
                android.graphics.Color.parseColor("#E8F5E9"),
                listOf("debt_collect", "business", "profit", "bonus", "subsidy", "salary", "investment_income").map { getCategory(it) }
            ))
        }

        val adapter = CategoryGridAdapter(items) { category ->
            onCategorySelected?.invoke(category)
            dismiss()
        }
        
        val spanCount = 4
        val layoutManager = GridLayoutManager(requireContext(), spanCount)
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                // Now every item is a full Section (Span 1 of a 1-column grid or Span 4 of 4-column)
                // Actually, if we use a single column RecyclerView, just use span 1.
                return 4
            }
        }
        
        binding.rvCategories.apply {
            this.layoutManager = layoutManager
            this.adapter = adapter
        }
    }
    
    private fun getCategory(id: String): CategoryGridAdapter.Category {
        return CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == id } 
            ?: CategoryGridAdapter.Category(id, "Other", "❓")
    }
    
    private fun setupClickListeners() {
        binding.btnAddCustom.setOnClickListener {
            // TODO: Show custom category dialog
        }
        
        binding.btnClose.setOnClickListener {
            dismiss()
        }
    }
    
    fun setOnCategorySelectedListener(listener: (CategoryGridAdapter.Category) -> Unit) {
        onCategorySelected = listener
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        const val TAG = "CategoryPickerBottomSheet"
        private const val ARG_IS_EXPENSE = "is_expense"
        
        fun newInstance(isExpense: Boolean = true): CategoryPickerBottomSheet {
            val fragment = CategoryPickerBottomSheet()
            val args = Bundle()
            args.putBoolean(ARG_IS_EXPENSE, isExpense)
            fragment.arguments = args
            return fragment
        }
    }
}
