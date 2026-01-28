package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
// import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import java.text.SimpleDateFormat
import java.util.*
import com.chulo.kaching.data.WalletType

// Transaction data class for display
data class TransactionDisplay(
    val id: Int,
    val name: String,
    val category: String,
    val amount: Long,
    val isExpense: Boolean,
    val timestamp: Long,
    val iconResId: Int = R.drawable.ic_cat_grid,
    val walletType: WalletType = WalletType.CASH
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllTransactionsScreen(
    expenses: List<TransactionDisplay>,
    incomes: List<TransactionDisplay>,
    totalEarnings: Long,
    onBack: () -> Unit,
    onTransactionClick: (TransactionDisplay) -> Unit = {},
    onTransactionDelete: (TransactionDisplay) -> Unit = {},
    showBackButton: Boolean = true
) {
    var isExpensesExpanded by remember { mutableStateOf(false) }
    var isIncomeExpanded by remember { mutableStateOf(false) }
    val ExpandedHeight = 500.dp
    val CollapsedHeight = 200.dp
    
    // Delete Confirmation State
    var showDeleteDialog by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionDisplay?>(null) }
    
    if (showDeleteDialog && transactionToDelete != null) {
        AlertDialog(
            onDismissRequest = { 
                showDeleteDialog = false 
                transactionToDelete = null
            },
            title = { Text("Delete Transaction?") },
            text = { Text("Are you sure you want to delete '${transactionToDelete?.name}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = { 
                        transactionToDelete?.let { onTransactionDelete(it) }
                        showDeleteDialog = false
                        transactionToDelete = null
                    }
                ) {
                    Text("Delete", color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { 
                        showDeleteDialog = false
                        transactionToDelete = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    val ExpenseRed = Color(0xFFE53935)
    val IncomeGreen = Color(0xFF43A047)
    val BackgroundColor = Color(0xFFF8F9FA)

    val CardColor = Color.White
    val TextPrimary = Color(0xFF1A1A2E)
    val TextSecondary = Color(0xFF6B7280)
    val AccentBlue = Color(0xFF4F8CFF)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "All Transactions",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    if (showBackButton) {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.Default.ArrowBack,
                                contentDescription = "Back",
                                tint = TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundColor
                )
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Total Earnings Header
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = formatCurrency(totalEarnings),
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "My Total Earnings",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            // My Expenses Section (Renamed from All My Expenses)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "My Expenses",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        if (isExpensesExpanded) "Hide" else "See All",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        modifier = Modifier.clickable { isExpensesExpanded = !isExpensesExpanded }
                    )
                }
            }

            // Expense Items (show first 3)
            val displayedExpenses = if (isExpensesExpanded) expenses else expenses.take(3)
            
            items(
                items = displayedExpenses,
                key = { it.id }
            ) { transaction ->
                val dashTrans = mapToDashboardTransaction(transaction)
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = {
                        if (it == SwipeToDismissBoxValue.EndToStart) {
                            transactionToDelete = transaction
                            showDeleteDialog = true
                            false
                        } else {
                            false
                        }
                    },
                    positionalThreshold = { totalDistance -> totalDistance * 0.25f }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color = Color(0xFFFF1744) // Vibrant Red
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
                                .background(color)
                                .padding(horizontal = 24.dp), // More horizontal padding
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp) // Slightly larger icon
                            )
                        }
                    },
                    enableDismissFromStartToEnd = false
                ) {
                    SharedTransactionItem(
                        transaction = dashTrans,
                        onClick = { onTransactionClick(transaction) }
                    )
                }
            }

            // My Income Section (Renamed from All My Income)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "My Income",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                    Text(
                        if (isIncomeExpanded) "Hide" else "See All",
                        fontSize = 14.sp,
                        color = TextSecondary,
                        modifier = Modifier.clickable { isIncomeExpanded = !isIncomeExpanded }
                    )
                }
            }

            // Income Items (show first 3)
            val displayedIncomes = if (isIncomeExpanded) incomes else incomes.take(3)
            
            items(
                items = displayedIncomes,
                key = { it.id }
            ) { transaction ->
                val dashTrans = mapToDashboardTransaction(transaction)
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = {
                         if (it == SwipeToDismissBoxValue.EndToStart) {
                            transactionToDelete = transaction
                            showDeleteDialog = true
                            false
                        } else {
                            false
                        }
                    },
                    positionalThreshold = { totalDistance -> totalDistance * 0.25f }
                )

                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        val color = Color(0xFFFF1744) // Vibrant Red
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(16.dp))
                                .background(color)
                                .padding(horizontal = 24.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    },
                    enableDismissFromStartToEnd = false
                ) {
                    SharedTransactionItem(
                        transaction = dashTrans,
                        onClick = { onTransactionClick(transaction) }
                    )
                }
            }

            // Bottom spacer for navigation bar
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

// Helper to map legacy TransactionDisplay to shared DashboardTransaction
private fun mapToDashboardTransaction(tx: TransactionDisplay): DashboardTransaction {
    val formatter = java.text.DecimalFormat("#,###")
    val amountStr = "${formatter.format(tx.amount)}đ"
    val dateStr = java.text.SimpleDateFormat("HH:mm - dd/MM/yyyy", java.util.Locale.ENGLISH).format(java.util.Date(tx.timestamp))
    
    // Resolve helper info to get color/emoji
    val catInfo = getCategoryById(tx.category)
    
    return DashboardTransaction(
        id = tx.id,
        title = tx.name,
        amount = amountStr,
        rawAmount = tx.amount,
        date = dateStr,
        emoji = catInfo.emoji,
        color = catInfo.color,
        isExpense = tx.isExpense,
        content = tx.name,
        category = tx.category,
        timestamp = tx.timestamp,
        walletType = tx.walletType
    )
}

private fun formatCurrency(amount: Long): String {
    val formatter = java.text.DecimalFormat("#,###")
    return "${formatter.format(amount)}đ"
}

private fun formatTransactionDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.ENGLISH)
    return sdf.format(Date(timestamp))
}

// Preview helper
@Composable
fun AllTransactionsScreenPreview() {
    val sampleExpenses = listOf(
        TransactionDisplay(1, "Grocery Shopping", "shopping", 30049L, true, System.currentTimeMillis(), R.drawable.ic_cat_bag),
        TransactionDisplay(2, "Pay to Employees", "salary", 1240000L, true, System.currentTimeMillis() - 86400000, R.drawable.ic_cat_salary),
        TransactionDisplay(3, "Health Expenditures", "health", 28000L, true, System.currentTimeMillis() - 172800000, R.drawable.ic_cat_heart)
    )
    val sampleIncomes = listOf(
        TransactionDisplay(4, "Rental Income", "housing", 650000L, false, System.currentTimeMillis() - 86400000, R.drawable.ic_cat_house),
        TransactionDisplay(5, "Business Income", "business", 430000L, false, System.currentTimeMillis() - 172800000, R.drawable.ic_cat_chart),
        TransactionDisplay(6, "Payment from Eric", "general", 128000L, false, System.currentTimeMillis() - 259200000, R.drawable.ic_cat_grid)
    )

    AllTransactionsScreen(
        expenses = sampleExpenses,
        incomes = sampleIncomes,
        totalEarnings = 1240000,
        onBack = {},
        onTransactionDelete = {}
    )
}
