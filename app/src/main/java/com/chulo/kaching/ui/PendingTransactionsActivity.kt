package com.chulo.kaching.ui

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.adapters.PendingTransactionAdapter
import com.chulo.kaching.databinding.ActivityPendingTransactionsBinding
import kotlinx.coroutines.launch

class PendingTransactionsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPendingTransactionsBinding
    private lateinit var adapter: PendingTransactionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPendingTransactionsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupUI()
        loadData()
    }

    private fun setupUI() {
        binding.toolbar.setNavigationOnClickListener { finish() }
        
        adapter = PendingTransactionAdapter(
            onAccept = { pending ->
                lifecycleScope.launch {
                    val app = application as KachingApplication
                    app.pendingRepository.approveTransaction(pending)
                    Toast.makeText(this@PendingTransactionsActivity, "Transaction Approved", Toast.LENGTH_SHORT).show()
                    loadData()
                }
            },
            onDecline = { pending ->
                lifecycleScope.launch {
                    val app = application as KachingApplication
                    app.pendingRepository.rejectTransaction(pending)
                    Toast.makeText(this@PendingTransactionsActivity, "Transaction Declined", Toast.LENGTH_SHORT).show()
                    loadData()
                }
            }
        )
        
        binding.rvPending.layoutManager = LinearLayoutManager(this)
        binding.rvPending.adapter = adapter
    }

    private fun loadData() {
        lifecycleScope.launch {
            val app = application as KachingApplication
            val pendingList = app.pendingRepository.getAllPending()
            adapter.submitList(pendingList)
            
            if (pendingList.isEmpty()) {
                Toast.makeText(this@PendingTransactionsActivity, "No pending transactions", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}
