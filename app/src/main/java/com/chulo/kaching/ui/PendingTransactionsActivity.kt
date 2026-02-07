package com.chulo.kaching.ui

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.KachingComposeTheme
import com.chulo.kaching.ui.screens.PendingTransactionsScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PendingTransactionsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        val app = application as KachingApplication
        val repository = app.pendingRepository
        
        setContent {
            KachingComposeTheme {
                // Observe the flow of pending transactions
                val pendingTransactions by repository.getAllPendingFlow().collectAsState(initial = emptyList())
                
                PendingTransactionsScreen(
                    pendingTransactions = pendingTransactions,
                    onApprove = { transaction ->
                        CoroutineScope(Dispatchers.IO).launch {
                            repository.approveTransaction(transaction)
                            // Optional: Show toast on main thread or let UI update automatically
                        }
                    },
                    onReject = { transaction ->
                        CoroutineScope(Dispatchers.IO).launch {
                            repository.rejectTransaction(transaction)
                        }
                    },
                    onBack = {
                        finish()
                    },
                    onEdit = { transaction ->
                        // Launch AddExpenseActivity in Edit Mode
                        val intent = android.content.Intent(this@PendingTransactionsActivity, AddExpenseActivity::class.java).apply {
                            putExtra("pending_transaction_id", transaction.id)
                        }
                        startActivity(intent)
                    },
                    onRejectAll = {
                        CoroutineScope(Dispatchers.IO).launch {
                            repository.deleteAll()
                        }
                    }
                )
            }
        }
    }
}
