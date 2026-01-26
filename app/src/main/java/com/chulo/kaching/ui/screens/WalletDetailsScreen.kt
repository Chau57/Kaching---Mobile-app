@file:OptIn(ExperimentalMaterial3Api::class)

package com.chulo.kaching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.compose_demo.* // Reuse tokens
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.ui.WalletViewModel
import com.chulo.kaching.ui.WalletViewModelFactory

@Composable
fun WalletDetailsScreen(
    walletType: WalletType,
    onBack: () -> Unit,
    onEditBalance: () -> Unit // Navigate to "Enter Balance" screen or show dialog
) {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val viewModel: WalletViewModel = viewModel(
        factory = WalletViewModelFactory(app.repository, walletType)
    )

    val balance by viewModel.walletBalance.collectAsState(initial = 0L)
    val income by viewModel.walletIncome.collectAsState(initial = 0L)
    val expense by viewModel.walletExpense.collectAsState(initial = 0L)
    val transactions by viewModel.walletTransactions.collectAsState(initial = emptyList())

    val themeColor = if (walletType == WalletType.DIGITAL) Color(0xFF4CAF50) else Color(0xFFFFB300)
    val iconRes = if (walletType == WalletType.DIGITAL) R.drawable.ic_digital else R.drawable.ic_cash
    val walletName = if (walletType == WalletType.DIGITAL) "Digital Wallet" else "Cash Wallet"
    
    var showBalanceDialog by remember { mutableStateOf(false) }

    if (showBalanceDialog) {
        BalanceAdjustmentDialog(
            currentBalance = balance,
            onDismiss = { showBalanceDialog = false },
            onConfirm = { newBalance ->
                viewModel.adjustBalance(newBalance)
                showBalanceDialog = false
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(walletName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showBalanceDialog = true }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Balance")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = Color(0xFFF5F5F5)
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(8.dp))
                // Big Balance Card
                WalletBalanceCard(
                    balance = balance,
                    income = income,
                    expense = expense,
                    color = themeColor,
                    iconRes = iconRes
                )
            }

            item {
                Text(
                    "Recent Transactions",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextPrimary,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            if (transactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No transactions yet", color = TextSecondary)
                    }
                }
            } else {
                items(transactions) { transaction ->
                    // Map to Shared Model
                    // Use toDashboardTransaction from MainScreen (assumed accessible) or map manually
                    val dashboardTrans = transaction.toDashboardTransaction()
                    // Override title logic: If content is empty or generic, prefer category name
                    val finalTrans = if (transaction.content.isEmpty()) {
                        val catInfo = com.chulo.kaching.compose_demo.getCategoryById(transaction.category)
                        dashboardTrans.copy(title = catInfo.name)
                    } else dashboardTrans
                    
                    com.chulo.kaching.compose_demo.SharedTransactionItem(finalTrans, onClick = { /* TODO: Open Edit */ })
                }
            }
            
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}

@Composable
fun BalanceAdjustmentDialog(
    currentBalance: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var text by remember { mutableStateOf(currentBalance.toString()) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Balance") },
        text = {
            Column {
                Text("Enter the actual current balance for this wallet. An adjustment transaction will be created.", fontSize = 14.sp)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.all { c -> c.isDigit() }) text = it },
                    label = { Text("Balance") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = text.toLongOrNull()
                if (value != null) {
                    onConfirm(value)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun WalletBalanceCard(
    balance: Long,
    income: Long,
    expense: Long,
    color: Color,
    iconRes: Int
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    "Current Balance",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val formatter = java.text.DecimalFormat("#,###")
            Text(
                "${formatter.format(balance)}đ",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "Income",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                    Text(
                        "+${formatter.format(income)}đ",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "Expense",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp
                    )
                    Text(
                        "-${formatter.format(expense)}đ",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

// TransactionItemView removed in favor of SharedTransactionItem
