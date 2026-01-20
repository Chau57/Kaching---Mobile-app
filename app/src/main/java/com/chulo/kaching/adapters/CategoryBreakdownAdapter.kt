package com.chulo.kaching.adapters

import android.content.res.ColorStateList
import androidx.core.content.ContextCompat
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chulo.kaching.R
import com.chulo.kaching.data.CategoryTotal
import com.chulo.kaching.databinding.ItemCategoryBreakdownBinding
import java.text.NumberFormat
import java.util.*

/**
 * Adapter for category breakdown in Analytics.
 * Shows category with progress bar and budget info.
 */
class CategoryBreakdownAdapter : ListAdapter<CategoryTotal, CategoryBreakdownAdapter.ViewHolder>(DiffCallback()) {
    
    // Category styling (Kawaii Palette)
    private val categoryStyles = mapOf(
        "Food & Dining" to CategoryStyle("🍔", R.color.coral_pink, R.color.pink_50),
        "Transport" to CategoryStyle("🚗", R.color.candy_blue_dark, R.color.candy_blue_light),
        "Shopping" to CategoryStyle("🛍️", R.color.lavender_dark, R.color.lavender_light),
        "Entertainment" to CategoryStyle("🎬", R.color.peach_dark, R.color.peach_light),
        "Bills & Utilities" to CategoryStyle("💡", R.color.mint_dark, R.color.mint_light),
        "General" to CategoryStyle("💳", R.color.text_secondary, R.color.background_primary)
    )
    
    // Default budgets per category in VND
    private val categoryBudgets = mapOf(
        "Food & Dining" to 1500000L,    // 1.5M VND
        "Transport" to 800000L,          // 800K VND
        "Shopping" to 2000000L,          // 2M VND
        "Entertainment" to 1000000L,     // 1M VND
        "Bills & Utilities" to 1500000L, // 1.5M VND
        "General" to 1000000L            // 1M VND
    )
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCategoryBreakdownBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ViewHolder(private val binding: ItemCategoryBreakdownBinding) :
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(categoryTotal: CategoryTotal) {
            val context = binding.root.context
            val style = categoryStyles[categoryTotal.category] ?: categoryStyles["General"]!!
            val budget = categoryBudgets[categoryTotal.category] ?: 1000000L // Default 1M
            
            // Set emoji & icon background
            binding.tvCategoryEmoji.text = style.emoji
            val bgTint = ContextCompat.getColor(context, style.lightColor)
            // Apply 30% alpha to light color for softer background
            val softBg = androidx.core.graphics.ColorUtils.setAlphaComponent(bgTint, 80)
            
            // Assuming the parent of emoji TV is the FrameLayout with squircle background
            (binding.tvCategoryEmoji.parent as? android.view.View)?.backgroundTintList = 
                ColorStateList.valueOf(softBg)
            
            // Set category info
            binding.tvCategoryName.text = categoryTotal.category
            binding.tvTransactionCount.text = "${categoryTotal.count} Transactions"
            
            // Set amount info
            binding.tvAmount.text = formatCurrency(categoryTotal.total)
            binding.tvBudget.text = "of ${formatCurrency(budget)} budget"
            
            // Calculate progress
            val usedPercent = ((categoryTotal.total.toFloat() / budget) * 100).toInt().coerceIn(0, 100)
            binding.progressBar.progress = usedPercent
            
            // Set progress tint dynamically
            val progressColor = ContextCompat.getColor(context, style.darkColor)
            binding.progressBar.progressTintList = ColorStateList.valueOf(progressColor)
            
            binding.tvUsedPercent.text = "$usedPercent% used"
            
            // Set remaining and status
            val remaining = budget - categoryTotal.total
            
            if (remaining >= 0) {
                binding.tvRemaining.text = "${formatCurrency(remaining)} left"
                
                // Logic: > 90% used => Red (Near limit), else Emerald (On track)
                if (usedPercent > 90) {
                   binding.tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.status_near_limit))
                   binding.tvRemaining.text = "Near limit"
                } else {
                   // Use status_on_track (Green) or category color? HTML uses Green for "On track"
                   binding.tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.status_on_track))
                }
            } else {
                binding.tvRemaining.text = "Over budget!"
                binding.tvRemaining.setTextColor(ContextCompat.getColor(context, R.color.status_over_budget))
            }
        }
        
        private fun formatCurrency(amount: Long): String {
            val format = java.text.DecimalFormat("#,###")
            return "${format.format(amount)}đ"
        }
    }

    data class CategoryStyle(
        val emoji: String,
        val darkColor: Int,
        val lightColor: Int
    )
    
    class DiffCallback : DiffUtil.ItemCallback<CategoryTotal>() {
        override fun areItemsTheSame(oldItem: CategoryTotal, newItem: CategoryTotal): Boolean {
            return oldItem.category == newItem.category
        }
        
        override fun areContentsTheSame(oldItem: CategoryTotal, newItem: CategoryTotal): Boolean {
            return oldItem == newItem
        }
    }
}
