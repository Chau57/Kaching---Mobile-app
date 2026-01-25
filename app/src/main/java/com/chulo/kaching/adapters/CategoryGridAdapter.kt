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
            Category("food", "Food & Dining", "🍔", "#FF6B8A", com.chulo.kaching.R.drawable.ic_cat_food),
            Category("transport", "Transport", "🚗", "#4FC3F7", com.chulo.kaching.R.drawable.ic_cat_transport),
            Category("shopping", "Shopping", "🛍️", "#FFB74D", com.chulo.kaching.R.drawable.ic_cat_shopping),
            Category("entertainment", "Entertainment", "🎬", "#BA68C8", com.chulo.kaching.R.drawable.ic_cat_entertainment),
            Category("bills", "Bills & Utilities", "💡", "#FFD54F", com.chulo.kaching.R.drawable.ic_cat_bills),
            Category("health", "Health", "💊", "#81C784", com.chulo.kaching.R.drawable.ic_cat_health),
            Category("education", "Education", "📚", "#64B5F6", com.chulo.kaching.R.drawable.ic_cat_education),
            Category("travel", "Travel", "✈️", "#4DB6AC", null), // Need icon
            Category("beauty", "Beauty", "💄", "#F06292", com.chulo.kaching.R.drawable.ic_cat_beauty),
            Category("gifts", "Gifts", "🎁", "#E57373", null), // Need icon
            Category("pets", "Pets", "🐾", "#A1887F", null), // Need icon
            Category("general", "General", "💳", "#90A4AE", null),
            Category("family", "Family", "🫂", "#9C27B0", com.chulo.kaching.R.drawable.ic_cat_family),
            Category("uncategorized", "Chưa phân loại", "❓", "#9E9E9E", null) // Low confidence fallback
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
