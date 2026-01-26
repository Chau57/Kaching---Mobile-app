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
            items.add(CategoryGridAdapter.ListItem.Header("Daily Expenses", android.graphics.Color.parseColor("#FF9800")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("supermarket")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("dining")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("transport")))
            
            // Group 2: Incidental Expenses - Yellow
            items.add(CategoryGridAdapter.ListItem.Header("Incidental Expenses", android.graphics.Color.parseColor("#FFC107")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("shopping")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("entertainment")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("beauty")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("health")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("charity")))
            
            // Group 3: Fixed Expenses - Blue
            items.add(CategoryGridAdapter.ListItem.Header("Fixed Expenses", android.graphics.Color.parseColor("#2196F3")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("bills")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("housing")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("education")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("family")))
            
            // Group 4: Investment - Green
             items.add(CategoryGridAdapter.ListItem.Header("Investment", android.graphics.Color.parseColor("#4CAF50")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("invest")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("study")))
            
        } else {
            // INCOME CATEGORIES
            items.add(CategoryGridAdapter.ListItem.Header("Income Sources", android.graphics.Color.parseColor("#4CAF50")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("debt")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("business")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("profit")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("bonus")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("allowance")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("salary")))
            items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("income"))) // Generic Income
        }

        val adapter = CategoryGridAdapter(items) { category ->
            onCategorySelected?.invoke(category)
            dismiss()
        }
        
        val layoutManager = GridLayoutManager(requireContext(), 1)
        // No need for spanSizeLookup as all items are full width (span 1 of 1)
        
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
