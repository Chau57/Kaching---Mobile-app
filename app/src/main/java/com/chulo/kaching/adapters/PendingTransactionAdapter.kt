package com.chulo.kaching.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.chulo.kaching.data.PendingTransaction
import com.chulo.kaching.databinding.ItemPendingTransactionBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PendingTransactionAdapter(
    private val onAccept: (PendingTransaction) -> Unit,
    private val onDecline: (PendingTransaction) -> Unit
) : ListAdapter<PendingTransaction, PendingTransactionAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemPendingTransactionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ViewHolder(private val binding: ItemPendingTransactionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: PendingTransaction) {
            binding.tvContent.text = item.content
            binding.tvAmount.text = formatCurrency(item.amount)
            binding.tvCategory.text = item.category
            binding.tvDate.text = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(item.timestamp))

            binding.btnAccept.setOnClickListener { onAccept(item) }
            binding.btnDecline.setOnClickListener { onDecline(item) }
        }
        
        private fun formatCurrency(amount: Long): String {
             return String.format("%,d đ", amount)
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<PendingTransaction>() {
        override fun areItemsTheSame(oldItem: PendingTransaction, newItem: PendingTransaction): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: PendingTransaction, newItem: PendingTransaction): Boolean {
            return oldItem == newItem
        }
    }
}
