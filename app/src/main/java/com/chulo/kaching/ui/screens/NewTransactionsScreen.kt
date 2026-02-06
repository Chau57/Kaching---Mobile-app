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
import com.chulo.kaching.R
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
    _onMarkAsViewed: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication

    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(app.repository, app.budgetRepository, app.pendingRepository)
    )

    val notifications by viewModel.notifications.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Notifications",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp
                        )
                        Text(
                            text = "${notifications.size} unread",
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
        if (notifications.isEmpty()) {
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
                        text = "No new notifications",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.Gray
                    )
                    Text(
                        text = "You're all caught up!",
                        fontSize = 14.sp,
                        color = Color.Gray.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center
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
                    items = notifications,
                    key = { item -> 
                        when(item) {
                            is DashboardViewModel.NotificationUiModel.PendingItem -> "pending_${item.pendingTransaction.id}"
                            is DashboardViewModel.NotificationUiModel.BudgetAlertItem -> "budget_${item.key}"
                        }
                    }
                ) { item ->
                    when (item) {
                        is DashboardViewModel.NotificationUiModel.PendingItem -> {
                            PendingTransactionCard(
                                pending = item.pendingTransaction,
                                onApprove = { viewModel.approveTransaction(it) },
                                onReject = { viewModel.rejectTransaction(it) }
                            )
                        }
                        is DashboardViewModel.NotificationUiModel.BudgetAlertItem -> {
                            BudgetAlertCard(
                                item = item,
                                onDismiss = { viewModel.dismissBudgetAlert(context, item.key) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PendingTransactionCard(
    pending: com.chulo.kaching.data.PendingTransaction,
    onApprove: (com.chulo.kaching.data.PendingTransaction) -> Unit,
    onReject: (com.chulo.kaching.data.PendingTransaction) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Icon based on source
                Icon(
                    imageVector = Icons.Default.Notifications, // Placeholder or specific icon
                    contentDescription = null,
                    tint = CoralPink,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Transaction Detected",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = CoralPink
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = pending.content,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${java.text.DecimalFormat("#,###").format(pending.amount)}đ",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = if (pending.isExpense) Expense else LegacyIncome
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { onReject(pending) },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Gray)
                ) {
                    Text("Decline")
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onApprove(pending) },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink)
                ) {
                    Text("Approve")
                }
            }
        }
    }
}

@Composable
fun BudgetAlertCard(
    item: DashboardViewModel.NotificationUiModel.BudgetAlertItem,
    onDismiss: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE)), // Light Red bg
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_cat_bag), // Warning icon better
                    contentDescription = null,
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Budget Exceeded",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFFD32F2F)
                )
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "You've exceeded your budget for ${item.category}",
                fontSize = 16.sp
            )
            
            val percent = (item.spent.toFloat() / item.limit.toFloat()) * 100
            Text(
                text = "Spent: ${java.text.DecimalFormat("#,###").format(item.spent)}đ / ${java.text.DecimalFormat("#,###").format(item.limit)}đ (${percent.toInt()}%)",
                fontSize = 14.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFFD32F2F))
                ) {
                    Text("Dismiss")
                }
            }
        }
    }
}


