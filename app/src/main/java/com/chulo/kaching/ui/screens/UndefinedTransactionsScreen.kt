package com.chulo.kaching.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.compose_demo.*
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UndefinedTransactionsScreen(
    onBack: () -> Unit,
    repository: TransactionRepository
) {
    // Handle back button press to return to AnalyticsScreen
    BackHandler { onBack() }

    val context = LocalContext.current
    val allTransactions by repository.allTransactions.collectAsState(initial = emptyList())
    val undefinedTransactions = remember(allTransactions) {
        allTransactions.filter { 
            it.category.equals("undefined", ignoreCase = true) || 
            it.category.equals("general", ignoreCase = true) 
        }
    }

    val BackgroundColor = Color(0xFFF8F9FA)
    val TextPrimaryColor = Color(0xFF1A1A2E)
    val TextSecondaryColor = Color(0xFF6B7280)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Undefined Transactions",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = TextPrimaryColor
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimaryColor
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundColor
                )
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        if (undefinedTransactions.isEmpty()) {
             Box(
                 modifier = Modifier
                     .fillMaxSize()
                     .padding(padding),
                 contentAlignment = Alignment.Center
             ) {
                 Column(horizontalAlignment = Alignment.CenterHorizontally) {
                     Text("🎉", fontSize = 48.sp)
                     Spacer(modifier = Modifier.height(16.dp))
                     Text(
                         "All transactions are categorized!",
                         color = TextSecondaryColor,
                         fontWeight = FontWeight.Medium
                     )
                 }
             }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Text(
                        text = "${undefinedTransactions.size} transactions need categorization",
                        fontSize = 14.sp,
                        color = TextSecondaryColor,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }

                items(undefinedTransactions) { transaction ->
                    val dashTransaction = transaction.toSharedDashboardTransaction()
                    SharedTransactionItem(
                        transaction = dashTransaction,
                        onClick = {
                            // Open AddExpenseActivity for editing, same as All Transactions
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

                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

// Extension to convert Transaction to DashboardTransaction for SharedTransactionItem
private fun Transaction.toSharedDashboardTransaction(): DashboardTransaction {
    val formatter = DecimalFormat("#,###")
    val amountStr = "${formatter.format(this.amount)}đ"
    val dateStr = SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.getDefault()).format(Date(this.timestamp))

    val catInfo = getCategoryById(this.category)

    return DashboardTransaction(
        id = this.id,
        title = if (this.content.isNotEmpty()) this.content else catInfo.name,
        amount = amountStr,
        rawAmount = this.amount,
        date = dateStr,
        emoji = catInfo.emoji,
        color = catInfo.color,
        isExpense = this.isExpense,
        content = this.content,
        category = this.category,
        timestamp = this.timestamp,
        walletType = this.walletType
    )
}
