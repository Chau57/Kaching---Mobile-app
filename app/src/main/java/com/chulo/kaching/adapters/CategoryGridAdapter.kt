package com.chulo.kaching.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.chulo.kaching.databinding.ItemCategoryGridBinding
import com.chulo.kaching.databinding.ItemCategoryHeaderBinding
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
        data class Header(val title: String, val color: Int) : ListItem()
        data class CategoryItem(val category: Category) : ListItem()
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
            Category("income", "Income", "💰", "#66BB6A", null),
            Category("salary", "Salary", "💼", "#9575CD", com.chulo.kaching.R.drawable.ic_cat_salary),
            Category("bonus", "Bonus", "🪙", "#FFD54F", com.chulo.kaching.R.drawable.ic_cat_bonus),
            Category("business", "Business", "📊", "#4CAF50", com.chulo.kaching.R.drawable.ic_cat_chart),
            Category("debt", "Debt Collection", "🔁", "#FF9800", com.chulo.kaching.R.drawable.ic_cat_debt),
            Category("profit", "Profit", "🌱", "#4CAF50", com.chulo.kaching.R.drawable.ic_cat_profit),
            Category("allowance", "Allowance", "💵", "#F48FB1", com.chulo.kaching.R.drawable.ic_cat_allowance),
            
            // Other
            Category("general", "General", "📝", "#90A4AE", com.chulo.kaching.R.drawable.ic_cat_grid),
            Category("other", "Other", "📝", "#90A4AE", com.chulo.kaching.R.drawable.ic_cat_grid),
            Category("undefined", "Undefined", "❓", "#9E9E9E", com.chulo.kaching.R.drawable.ic_cat_undefined)
        )
    }

    override fun getItemViewType(position: Int): Int {
        return when (items[position]) {
            is ListItem.Header -> TYPE_HEADER
            is ListItem.CategoryItem -> TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            TYPE_HEADER -> {
                val binding = ItemCategoryHeaderBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                HeaderViewHolder(binding)
            }
            else -> {
                val binding = ItemCategoryGridBinding.inflate(
                    LayoutInflater.from(parent.context), parent, false
                )
                CategoryViewHolder(binding)
            }
        }
    }
    
    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is ListItem.Header -> (holder as HeaderViewHolder).bind(item)
            is ListItem.CategoryItem -> (holder as CategoryViewHolder).bind(item.category)
        }
    }
    
    override fun getItemCount() = items.size
    
    inner class HeaderViewHolder(private val binding: ItemCategoryHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(header: ListItem.Header) {
            binding.tvHeader.text = header.title
            binding.tvHeader.setTextColor(header.color)
            binding.ivIcon.setColorFilter(header.color)
            binding.ivIcon.visibility = View.VISIBLE
        }
    }
    
    inner class CategoryViewHolder(private val binding: ItemCategoryGridBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(category: Category) {
            binding.tvName.text = category.name
            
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
