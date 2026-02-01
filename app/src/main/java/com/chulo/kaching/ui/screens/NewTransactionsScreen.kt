package com.chulo.kaching.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.ui.DashboardViewModel
import com.chulo.kaching.ui.DashboardViewModelFactory
import com.chulo.kaching.util.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * NewTransactionsScreen - Shows all transactions added since the user last viewed
 * Features: View (tap to edit), Swipe to delete
 * Special behavior:
 * - When editing a transaction, turn off its highlight but keep it in the list
 * - Only mark all as viewed when LEAVING the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NewTransactionsScreen(
    onBack: () -> Unit,
    onMarkAsViewed: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = context.applicationContext as KachingApplication

    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(app.repository)
    )

    val allTransactions by viewModel.allTransactions.collectAsState()

    // Get last viewed timestamp (captured once on entry)
    val lastViewedTimestamp = remember {
        UserPreferences.getLastViewedTransactionsTimestamp(context)
    }

    // Get viewed transaction IDs at the time of entry (captured once)
    val viewedTransactionIdsOnEntry = remember {
        UserPreferences.getViewedTransactionIds(context)
    }

    // Determine which transactions were "new" when entering this screen (immutable list)
    val newTransactionIdsOnEntry = remember(allTransactions) {
        allTransactions.filter {
            it.timestamp > lastViewedTimestamp && it.id !in viewedTransactionIdsOnEntry
        }.map { it.id }.toSet()
    }

    // Local state to track which transactions have been clicked/edited on this screen
    // These will not show highlight but remain in the list
    var locallyViewedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    // Filter transactions to show: those that were new on entry
    val newTransactions = remember(allTransactions, newTransactionIdsOnEntry) {
        allTransactions.filter { it.id in newTransactionIdsOnEntry }
            .sortedByDescending { it.timestamp }
    }

    // Mark all new transactions as viewed when LEAVING the screen (not on access)
    DisposableEffect(Unit) {
        onDispose {
            if (newTransactionIdsOnEntry.isNotEmpty()) {
                UserPreferences.markTransactionsAsViewed(context, newTransactionIdsOnEntry.toList())
            }
            UserPreferences.markTransactionsAsViewed(context)
            onMarkAsViewed()
        }
    }

    // Transaction to delete (for confirmation dialog)
    var transactionToDelete by remember { mutableStateOf<Transaction?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "New Transactions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "${newTransactions.size} new transactions",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        containerColor = Color(0xFFFAFAFA)
    ) { paddingValues ->
        if (newTransactions.isEmpty()) {
            // Empty state
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = Color.Gray.copy(alpha = 0.5f),
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "No new transactions",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Text(
                        text = "All caught up! New transactions will appear here.",
                        fontSize = 14.sp,
                        color = Color.Gray.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 32.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = newTransactions,
                    key = { it.id }
                ) { transaction ->
                    // Show highlight only if not locally viewed on this screen
                    val isNew = transaction.id !in locallyViewedIds
                    val dashTransaction = transaction.toDashboardTransaction(isNew = isNew)

                    // Swipe to delete state
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = {
                            if (it == SwipeToDismissBoxValue.EndToStart) {
                                transactionToDelete = transaction
                                false // Don't dismiss immediately, show dialog first
                            } else {
                                false
                            }
                        },
                        positionalThreshold = { totalDistance -> totalDistance * 0.25f }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFFFF1744))
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Delete",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        },
                        enableDismissFromStartToEnd = false
                    ) {
                        // Transaction item - highlighting is handled by SharedTransactionItem via isNew flag
                        SharedTransactionItem(
                            transaction = dashTransaction,
                            onClick = {
                                // Mark as locally viewed (turn off highlight on this screen)
                                locallyViewedIds = locallyViewedIds + transaction.id

                                // Also mark globally as viewed (turn off highlight elsewhere)
                                UserPreferences.markTransactionAsViewed(context, transaction.id)

                                val intent = Intent(context, AddExpenseActivity::class.java).apply {
                                    putExtra(AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id)
                                    putExtra(AddExpenseActivity.EXTRA_AMOUNT, transaction.amount)
                                    putExtra(AddExpenseActivity.EXTRA_NOTE, transaction.content)
                                    putExtra(AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                                    putExtra(AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                                    putExtra(AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
                                    putExtra(AddExpenseActivity.EXTRA_WALLET_TYPE, transaction.walletType.name)
                                }
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }
    }

    // Delete confirmation dialog
    if (transactionToDelete != null) {
        AlertDialog(
            onDismissRequest = { transactionToDelete = null },
            title = { Text("Delete Transaction") },
            text = {
                Text("Are you sure you want to delete this transaction? This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        transactionToDelete?.let { tx ->
                            scope.launch(Dispatchers.IO) {
                                app.repository.deleteById(tx.id)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(context, "Transaction deleted", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                        transactionToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935))
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { transactionToDelete = null }) {
                    Text("Cancel", color = Color.Gray)
                }
            }
        )
    }
}


