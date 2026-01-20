package com.chulo.kaching.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.databinding.ItemTransactionLinearBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Adapter for transaction list in Dashboard.
 * Shows transactions in a vertical list.
 */
class TransactionGridAdapter(
    private val onItemClick: (Transaction) -> Unit
) : ListAdapter<Transaction, TransactionGridAdapter.ViewHolder>(DiffCallback()) {
    
    // Category emoji mapping
    private val categoryEmojis = mapOf(
        "Food & Dining" to "🍔",
        "Transport" to "🚗",
        "Shopping" to "🛍️",
        "Entertainment" to "🎬",
        "Bills & Utilities" to "💡",
        "General" to "💳",
        "Health" to "💊",
        "Education" to "📚",
        "Travel" to "✈️",
        "Beauty" to "💄",
        "Gifts" to "🎁",
        "Pets" to "🐾",
        "Family" to "🫂"
    ) // Updated mapping with new emojis/icons logic if needed, but keeping simple for now
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTransactionLinearBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }
    
    inner class ViewHolder(private val binding: ItemTransactionLinearBinding) : 
        RecyclerView.ViewHolder(binding.root) {
        
        fun bind(transaction: Transaction) {
            // ... existing bind logic ...
            // Mapping category name to emoji if possible, or use icon resource if we had access
            binding.tvEmoji.text = categoryEmojis[transaction.category] ?: "💳"
            binding.tvTitle.text = transaction.content
            binding.tvTime.text = formatTime(transaction.timestamp)
            
            // Format amount
            val format = java.text.DecimalFormat("#,###")
            val absAmount = java.lang.Math.abs(transaction.amount)
            val context = binding.root.context
            
            if (transaction.isExpense) {
                binding.tvAmount.text = "-${format.format(absAmount)}đ"
                binding.tvAmount.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.dark_purple))
            } else {
                binding.tvAmount.text = "+${format.format(absAmount)}đ"
                binding.tvAmount.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.emerald_400))
            }
            
            binding.root.setOnClickListener {
                onItemClick(transaction)
            }
        }
        
        private fun formatTime(timestamp: Long): String {
            val sdf = SimpleDateFormat("MMM dd • hh:mm a", Locale.getDefault())
            return sdf.format(Date(timestamp)).uppercase()
        }
    }
    
    class DiffCallback : DiffUtil.ItemCallback<Transaction>() {
        override fun areItemsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: Transaction, newItem: Transaction): Boolean {
            return oldItem == newItem
        }
    }
}
