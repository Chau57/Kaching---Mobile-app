package com.chulo.kaching.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chulo.kaching.databinding.ItemCategoryGridBinding
import com.chulo.kaching.databinding.ItemCategoryHeaderBinding
import com.chulo.kaching.databinding.ItemCategorySectionBinding
import android.view.View

/**
 * Adapter for category picker grid with Headers.
 */
class CategoryGridAdapter(
    private val items: List<ListItem>,
    private val onCategorySelected: (Category) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    
    private var selectedPosition = -1 // Note: Selection logic might need adjustment with Headers
    
    sealed class ListItem {
        data class Section(val title: String, val color: Int, val categories: List<Category>) : ListItem()
        // Kept for flexibility if needed, but primary is Section
        data class Header(val title: String, val color: Int) : ListItem()
        data class CategoryItem(val category: Category) : ListItem()
        object SectionDivider : ListItem()
    }
    
    /**
     * Category data class for UI display.
     */
    data class Category(
        val id: String,
        val name: String,
        val emoji: String,
        val colorHex: String = "#FF6B8A",
        val iconResId: Int? = null
    )
    
    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ITEM = 1
        const val TYPE_DIVIDER = 2
        const val TYPE_SECTION = 3
        
        val DEFAULT_CATEGORIES = listOf(
            // Daily
            Category("supermarket", "Supermarket", "🛒", "#FF7043", com.chulo.kaching.R.drawable.ic_cat_supermarket),
            Category("dining", "Dining", "🍽️", "#4CAF50", com.chulo.kaching.R.drawable.ic_cat_dining),
            Category("transport", "Transport", "🚗", "#42A5F5", com.chulo.kaching.R.drawable.ic_cat_car),
            
            // Incidental
            Category("shopping", "Shopping", "🛍️", "#EC407A", com.chulo.kaching.R.drawable.ic_cat_bag),
            Category("entertainment", "Entertainment", "🎬", "#AB47BC", com.chulo.kaching.R.drawable.ic_cat_movie),
            Category("beauty", "Beauty", "💄", "#F48FB1", com.chulo.kaching.R.drawable.ic_cat_beautify),
            Category("health", "Health", "❤️", "#EF5350", com.chulo.kaching.R.drawable.ic_cat_heart),
            Category("education", "Education", "🎓", "#5C6BC0", com.chulo.kaching.R.drawable.ic_cat_graduation),
            Category("charity", "Charity", "🤝", "#26A69A", com.chulo.kaching.R.drawable.ic_cat_charity),
            
            // Fixed
            Category("bills", "Bills", "📄", "#78909C", com.chulo.kaching.R.drawable.ic_cat_receipt),
            Category("housing", "Housing", "🏠", "#8D6E63", com.chulo.kaching.R.drawable.ic_cat_house),
            Category("family", "Family", "👥", "#FF8A65", com.chulo.kaching.R.drawable.ic_cat_people),
            
            // Investment
            Category("invest", "Invest", "📈", "#66BB6A", com.chulo.kaching.R.drawable.ic_cat_invest),
            Category("study", "Study", "📚", "#29B6F6", com.chulo.kaching.R.drawable.ic_cat_book),
            
            // Income
            // Income
            Category("salary", "Salary", "💼", "#9575CD", com.chulo.kaching.R.drawable.ic_cat_salary),
            Category("bonus", "Bonus", "🪙", "#FFD54F", com.chulo.kaching.R.drawable.ic_cat_bonus),
            Category("business", "Business", "📊", "#4CAF50", com.chulo.kaching.R.drawable.ic_cat_chart),
            Category("profit", "Profit", "🌱", "#4CAF50", com.chulo.kaching.R.drawable.ic_cat_profit),
            Category("debt_collect", "Debt", "💳", "#F48FB1", com.chulo.kaching.R.drawable.ic_cat_debt),
            Category("subsidy", "Subsidy", "💵", "#4DB6AC", com.chulo.kaching.R.drawable.ic_cat_subsidy),
            Category("investment_income", "Invest", "📈", "#26A69A", com.chulo.kaching.R.drawable.ic_cat_invest),
            
            // Other (Undefined for uncategorized, Other for opening all categories)
            Category("undefined", "Undefined", "❓", "#9E9E9E", com.chulo.kaching.R.drawable.ic_cat_undefined),
            Category("other", "Other", "📁", "#607D8B", com.chulo.kaching.R.drawable.ic_cat_other)
        )
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is ListItem.Section -> TYPE_SECTION
            is ListItem.Header -> TYPE_HEADER
            is ListItem.CategoryItem -> TYPE_ITEM
            is ListItem.SectionDivider -> TYPE_DIVIDER
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_SECTION -> {
                SectionViewHolder(
                    ItemCategorySectionBinding.inflate(
                        LayoutInflater.from(parent.context), parent, false
                    )
                )
            }
            TYPE_HEADER -> {
                val binding = ItemCategoryHeaderBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                HeaderViewHolder(binding)
            }
            TYPE_DIVIDER -> {
                View(parent.context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 24 * density().toInt())
                }.let { object : RecyclerView.ViewHolder(it) {} }
            }
            else -> {
                val binding = ItemCategoryGridBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                CategoryViewHolder(binding)
            }
        }
    }

    private fun View.density() = context.resources.displayMetrics.density
    
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is ListItem.Section -> (holder as SectionViewHolder).bind(item)
            is ListItem.Header -> (holder as HeaderViewHolder).bind(item)
            is ListItem.SectionDivider -> { /* Gap filler */ }
            is ListItem.CategoryItem -> {
                // Determine if this is the last row of the section
                // Look ahead to find SectionDivider or End within the next spanCount items
                var isBottomRow = false
                val spanCount = 4 // Assuming 4 columns as set in BottomSheet
                
                // Find next SectionDivider or boundary
                var nextDividerPos = items.size
                for (i in position + 1 until items.size) {
                    if (items[i] is ListItem.SectionDivider) {
                        nextDividerPos = i
                        break
                    }
                }
                
                // If the next divider is beyond the current row's potential items, it's NOT the last row
                // The current item's index in the category list part needs to be considered.
                // But easier: check if there are ANY CategoryItems more than 4 positions away but before the next divider.
                
                // Simpler check for a grid: If all items from position + 1 to nextDividerPos are NOT CategoryItems? 
                // No, just check if ANY CategoryItem exists in the next row.
                val itemsLeftInSection = nextDividerPos - position - 1
                
                // Find out how many items are in the current row including this one
                // This is complex without knowing the column. 
                // Let's assume if position + 4 >= nextDividerPos, it might be the last row.
                if (position + spanCount >= nextDividerPos) {
                   isBottomRow = true
                }
                
                (holder as CategoryViewHolder).bind(item.category, isBottomRow)
            }
        }
    }
    
    override fun getItemCount() = items.size
    
    inner class SectionViewHolder(private val binding: ItemCategorySectionBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(section: ListItem.Section) {
            // 1. Style Header
            binding.tvHeader.text = section.title
            binding.headerContainer.setBackgroundColor(section.color)
            
            val darkerColor = when {
                section.title.contains("Daily", true) -> android.graphics.Color.parseColor("#E65100") // Deep Orange
                section.title.contains("Incidental", true) -> android.graphics.Color.parseColor("#FBC02D") // Deep Yellow
                section.title.contains("Fixed", true) -> android.graphics.Color.parseColor("#0D47A1") // Dark Blue
                section.title.contains("Investment", true) || section.title.contains("Income", true) -> android.graphics.Color.parseColor("#1B5E20") // Dark Green
                else -> android.graphics.Color.BLACK
            }
            binding.tvHeader.setTextColor(darkerColor)
            binding.ivIcon.setColorFilter(darkerColor)
            
            val headerIcon = when {
                section.title.contains("Daily", true) -> com.chulo.kaching.R.drawable.ic_cat_receipt
                section.title.contains("Incidental", true) -> com.chulo.kaching.R.drawable.ic_cat_other
                section.title.contains("Fixed", true) -> com.chulo.kaching.R.drawable.ic_cat_house
                section.title.contains("Investment", true) -> com.chulo.kaching.R.drawable.ic_cat_invest
                else -> com.chulo.kaching.R.drawable.ic_cat_bonus
            }
            binding.ivIcon.setImageResource(headerIcon)
            
            // 2. Build Grid
            binding.gridCategories.removeAllViews()
            binding.gridCategories.setBackgroundColor(android.graphics.Color.WHITE) // Strict White Background
            val inflater = LayoutInflater.from(binding.root.context)
            
            section.categories.forEach { category ->
                val itemBinding = ItemCategoryGridBinding.inflate(inflater, binding.gridCategories, false)
                
                itemBinding.tvName.text = category.name
                itemBinding.root.setBackgroundColor(android.graphics.Color.WHITE) // Ensure white instead of pink
                
                if (category.iconResId != null) {
                    itemBinding.ivIcon.visibility = View.VISIBLE
                    itemBinding.tvEmoji.visibility = View.GONE
                    itemBinding.ivIcon.setImageResource(category.iconResId)
                } else {
                    itemBinding.ivIcon.visibility = View.GONE
                    itemBinding.tvEmoji.visibility = View.VISIBLE
                    itemBinding.tvEmoji.text = category.emoji
                }
                
                itemBinding.root.setOnClickListener {
                    onCategorySelected(category)
                }
                
                // Set layout params for GridLayout
                val params = android.widget.GridLayout.LayoutParams().apply {
                    width = 0
                    height = ViewGroup.LayoutParams.WRAP_CONTENT
                    columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1, 1f) // Always 1/4
                }
                itemBinding.root.layoutParams = params
                
                binding.gridCategories.addView(itemBinding.root)
            }
            
            // 3. Add Spacers to fill the 4-column grid (ensures each item is 1/4 width regardless of count)
            val remainder = section.categories.size % 4
            if (remainder != 0) {
                val spacersNeeded = 4 - remainder
                for (i in 0 until spacersNeeded) {
                    val spacer = View(binding.root.context)
                    val params = android.widget.GridLayout.LayoutParams().apply {
                        width = 0
                        height = 0
                        columnSpec = android.widget.GridLayout.spec(android.widget.GridLayout.UNDEFINED, 1, 1f)
                    }
                    spacer.layoutParams = params
                    binding.gridCategories.addView(spacer)
                }
            }
        }
    }

    inner class HeaderViewHolder(private val binding: ItemCategoryHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(header: ListItem.Header) {
            binding.tvHeader.text = header.title
            
            // Apply rounded top background and tint
            binding.root.setBackgroundResource(com.chulo.kaching.R.drawable.bg_category_header)
            binding.root.backgroundTintList = android.content.res.ColorStateList.valueOf(header.color)
            
            // Derive a darker color for text/icon for better contrast
            val darkerColor = when {
                header.title.contains("Daily", true) -> android.graphics.Color.parseColor("#E65100") // Deep Orange
                header.title.contains("Incidental", true) -> android.graphics.Color.parseColor("#FBC02D") // Deep Yellow
                header.title.contains("Fixed", true) -> android.graphics.Color.parseColor("#0D47A1") // Dark Blue
                header.title.contains("Investment", true) || header.title.contains("Income", true) -> android.graphics.Color.parseColor("#1B5E20") // Dark Green
                else -> android.graphics.Color.BLACK
            }
            
            binding.tvHeader.setTextColor(darkerColor)
            binding.ivIcon.setColorFilter(darkerColor)
            binding.ivIcon.visibility = View.VISIBLE
            
            // Set header icon based on group if possible, or default
            val headerIcon = when {
                header.title.contains("Daily", true) -> com.chulo.kaching.R.drawable.ic_cat_receipt
                header.title.contains("Incidental", true) -> com.chulo.kaching.R.drawable.ic_cat_other
                header.title.contains("Fixed", true) -> com.chulo.kaching.R.drawable.ic_cat_house
                header.title.contains("Investment", true) -> com.chulo.kaching.R.drawable.ic_cat_invest
                else -> com.chulo.kaching.R.drawable.ic_cat_bonus
            }
            binding.ivIcon.setImageResource(headerIcon)
        }
    }
    
    inner class CategoryViewHolder(private val binding: ItemCategoryGridBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(category: Category, isBottomRow: Boolean = false) {
            binding.tvName.text = category.name
            
            if (isBottomRow) {
                binding.root.setBackgroundResource(com.chulo.kaching.R.drawable.bg_category_item_bottom)
            } else {
                binding.root.setBackgroundColor(android.graphics.Color.WHITE)
            }
            
            if (category.iconResId != null) {
                binding.ivIcon.visibility = View.VISIBLE
                binding.tvEmoji.visibility = View.GONE
                binding.ivIcon.setImageResource(category.iconResId)
            } else {
                binding.ivIcon.visibility = View.GONE
                binding.tvEmoji.visibility = View.VISIBLE
                binding.tvEmoji.text = category.emoji
            }
            
            binding.root.setOnClickListener {
                onCategorySelected(category)
            }
        }
    }
}
