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
        // Build Grouped Data
        val items = mutableListOf<CategoryGridAdapter.ListItem>()
        
        // Group 1: Living Expenses (Chi tiêu - sinh hoạt) - Orange
        items.add(CategoryGridAdapter.ListItem.Header("Living Expenses", android.graphics.Color.parseColor("#FF9800")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("food")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("transport")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("bills")))
        
        // Group 2: Incurred Expenses (Chi phí phát sinh) - Yellow
        items.add(CategoryGridAdapter.ListItem.Header("Incurred Expenses", android.graphics.Color.parseColor("#FFC107")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("shopping")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("entertainment")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("beauty")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("health")))
        
        // Group 3: Fixed Expenses (Chi phí cố định) - Blue
        items.add(CategoryGridAdapter.ListItem.Header("Fixed Expenses", android.graphics.Color.parseColor("#2196F3")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("education")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("family")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("pets")))
        
        // Group 4: Others
        items.add(CategoryGridAdapter.ListItem.Header("Others", android.graphics.Color.parseColor("#9E9E9E")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("travel")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("gifts")))
        items.add(CategoryGridAdapter.ListItem.CategoryItem(getCategory("general")))

        val adapter = CategoryGridAdapter(items) { category ->
            onCategorySelected?.invoke(category)
            dismiss()
        }
        
        val layoutManager = GridLayoutManager(requireContext(), 4)
        layoutManager.spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
            override fun getSpanSize(position: Int): Int {
                return when (adapter.getItemViewType(position)) {
                    CategoryGridAdapter.TYPE_HEADER -> 4 // Full width
                    else -> 1 // Single column
                }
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
        
        fun newInstance(): CategoryPickerBottomSheet {
            return CategoryPickerBottomSheet()
        }
    }
}
