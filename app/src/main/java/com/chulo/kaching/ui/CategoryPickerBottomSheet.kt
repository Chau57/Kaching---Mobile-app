package com.chulo.kaching.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.GridLayoutManager
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.CustomCategory
import com.chulo.kaching.databinding.FragmentCategoryPickerBinding
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Category Picker BottomSheet.
 * Displays a grid of emoji categories for selection.
 */
class CategoryPickerBottomSheet : BottomSheetDialogFragment() {
    
    private var _binding: FragmentCategoryPickerBinding? = null
    private val binding get() = _binding!!
    
    private var onCategorySelected: ((CategoryGridAdapter.Category) -> Unit)? = null
    private var onAddCustomClick: (() -> Unit)? = null
    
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
        
        setupClickListeners()
        loadCategories()
    }
    
    private fun loadCategories() {
        val isExpense = arguments?.getBoolean(ARG_IS_EXPENSE, true) ?: true
        
        lifecycleScope.launch {
            // Load custom categories from Room
            val customCategories = withContext(Dispatchers.IO) {
                try {
                    val db = AppDatabase.getDatabase(requireContext())
                    if (isExpense) {
                        db.customCategoryDao().getExpenseCategories().first()
                    } else {
                        db.customCategoryDao().getIncomeCategories().first()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("CategoryPicker", "Failed to load custom categories", e)
                    emptyList()
                }
            }
            
            setupRecyclerView(isExpense, customCategories)
        }
    }
    
    private fun setupRecyclerView(isExpense: Boolean, customCategories: List<CustomCategory>) {
        // Group custom categories by parentGroup
        val dailyCustom = customCategories.filter { it.parentGroup == "daily" }
        val incidentalCustom = customCategories.filter { it.parentGroup == "incidental" }
        val fixedCustom = customCategories.filter { it.parentGroup == "fixed" }
        val investmentCustom = customCategories.filter { it.parentGroup == "investment" }
        val incomeCustom = customCategories.filter { it.parentGroup == null } // Income categories have no parentGroup
        
        // Build Grouped Data
        val items = mutableListOf<CategoryGridAdapter.ListItem>()
        
        if (isExpense) {
            // Group 1: Daily Expenses - Orange
            val dailyCategories = listOf("supermarket", "dining", "transport").map { getCategory(it) } +
                dailyCustom.map { it.toAdapterCategory() }
            items.add(CategoryGridAdapter.ListItem.Section(
                "Daily Expenses", 
                android.graphics.Color.parseColor("#FFF3E0"),
                dailyCategories
            ))
            
            // Group 2: Incidental Expenses - Yellow
            val incidentalCategories = listOf("shopping", "entertainment", "beauty", "health", "charity").map { getCategory(it) } +
                incidentalCustom.map { it.toAdapterCategory() }
            items.add(CategoryGridAdapter.ListItem.Section(
                "Incidental Expenses", 
                android.graphics.Color.parseColor("#FFFDE7"),
                incidentalCategories
            ))
            
            // Group 3: Fixed Expenses - Light Blue
            val fixedCategories = listOf("bills", "housing", "family").map { getCategory(it) } +
                fixedCustom.map { it.toAdapterCategory() }
            items.add(CategoryGridAdapter.ListItem.Section(
                "Fixed Expenses", 
                android.graphics.Color.parseColor("#E3F2FD"),
                fixedCategories
            ))
            
            // Group 4: Investment - Green
            val investCategories = listOf("invest", "study").map { getCategory(it) } +
                investmentCustom.map { it.toAdapterCategory() }
            items.add(CategoryGridAdapter.ListItem.Section(
                "Investment", 
                android.graphics.Color.parseColor("#E8F5E9"),
                investCategories
            ))
            
        } else {
            // INCOME CATEGORIES
            val incomeCategories = listOf("debt_collect", "business", "profit", "bonus", "subsidy", "salary", "investment_income").map { getCategory(it) } +
                incomeCustom.map { it.toAdapterCategory() }
            items.add(CategoryGridAdapter.ListItem.Section(
                "Income Sources", 
                android.graphics.Color.parseColor("#E8F5E9"),
                incomeCategories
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
                return 4
            }
        }
        
        binding.rvCategories.apply {
            this.layoutManager = layoutManager
            this.adapter = adapter
        }
    }
    
    private fun CustomCategory.toAdapterCategory(): CategoryGridAdapter.Category {
        return CategoryGridAdapter.Category(
            id = this.id,
            name = this.name,
            emoji = this.iconEmoji ?: "📁"
        )
    }
    
    private fun getCategory(id: String): CategoryGridAdapter.Category {
        return CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == id } 
            ?: CategoryGridAdapter.Category(id, "Other", "❓")
    }
    
    private fun setupClickListeners() {
        binding.btnAddCustom.setOnClickListener {
            onAddCustomClick?.invoke()
            dismiss()
        }
        
        binding.btnClose.setOnClickListener {
            dismiss()
        }
    }
    
    fun setOnCategorySelectedListener(listener: (CategoryGridAdapter.Category) -> Unit) {
        onCategorySelected = listener
    }

    fun setOnAddCustomClickListener(listener: () -> Unit) {
        onAddCustomClick = listener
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
