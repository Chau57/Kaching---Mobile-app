package com.chulo.kaching.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.KachingComposeTheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import com.chulo.kaching.ui.screens.PendingTransactionsPopup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Dialog-style Activity for approving/rejecting new transactions.
 * Shows as an overlay popup when a new transaction is detected.
 * Uses PendingTransactionsPopup composable to show the list of pending items.
 */
class TransactionApprovalActivity : ComponentActivity() {
    
    companion object {
        const val EXTRA_TRANSACTION_ID = "transaction_id"
        const val EXTRA_AMOUNT = "amount"
        const val EXTRA_CONTENT = "content"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_IS_EXPENSE = "is_expense"
        const val EXTRA_TIMESTAMP = "timestamp"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make this activity appear as a floating dialog
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        
        val app = application as KachingApplication
        val repository = app.pendingRepository
        
        setContent {
            KachingComposeTheme {
                // Observe all pending transactions to show in the popup list
                // Use null as initial state to distinguishing between "loading" and "empty"
                val pendingTransactionsState by repository.getAllPendingFlow().collectAsState(initial = null)
                
                // Auto-close if list is empty (but only after loading AND grace period)
                // This prevents the popup from closing immediately if the DB update is slightly delayed
                var isReadyToClose by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(500) // 500ms grace period
                    isReadyToClose = true
                }

                // Auto-close once data is loaded and there is nothing to review.
                // This also closes the popup after Approve/Reject actions when the list becomes empty.
                LaunchedEffect(pendingTransactionsState, isReadyToClose) {
                    if (isReadyToClose && pendingTransactionsState != null && pendingTransactionsState!!.isEmpty()) {
                        finish()
                    }
                }
                
                when {
                    pendingTransactionsState == null -> {
                        // Loading state: Room flow hasn't emitted yet.
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = Color.White)
                                Text(text = "Loading pending transactions...", color = Color.White)
                            }
                        }
                    }

                    pendingTransactionsState!!.isEmpty() -> {
                        // Will auto-close via LaunchedEffect; keep a neutral UI for a brief moment.
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "No pending transactions", color = Color.White)
                        }
                    }

                    else -> {
                        PendingTransactionsPopup(
                            pendingTransactions = pendingTransactionsState!!,
                            onApprove = { transaction ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    repository.approveTransaction(transaction)
                                }
                            },
                            onReject = { transaction ->
                                CoroutineScope(Dispatchers.IO).launch {
                                    repository.rejectTransaction(transaction)
                                }
                            },
                            onApproveAll = {
                                val currentList = pendingTransactionsState ?: emptyList()
                                CoroutineScope(Dispatchers.IO).launch {
                                    currentList.forEach {
                                        repository.approveTransaction(it)
                                    }
                                }
                            },
                            onRejectAll = {
                                CoroutineScope(Dispatchers.IO).launch {
                                    repository.deleteAll()
                                }
                                finish() // Close popup immediately
                            },
                            onSeeDetails = {
                                // Launch full screen activity
                                val intent = android.content.Intent(this@TransactionApprovalActivity, PendingTransactionsActivity::class.java)
                                startActivity(intent)
                                finish() // Close popup when going to details
                            },
                            onEdit = { transaction ->
                                // Launch AddExpenseActivity in Edit Mode for this pending transaction
                                val intent = android.content.Intent(this@TransactionApprovalActivity, AddExpenseActivity::class.java).apply {
                                    putExtra("pending_transaction_id", transaction.id)
                                }
                                startActivity(intent)
                                // Do not finish() here, so user can return to review other transactions
                            },
                            onDismiss = {
                                finish()
                            }
                        )
                    }
                }
            }
        }
    }
}
