package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

// Transaction data class for display
data class TransactionDisplay(
    val id: Long,
    val name: String,
    val category: String,
    val amount: Long,
    val isExpense: Boolean,
    val timestamp: Long,
    val iconResId: Int = R.drawable.ic_cat_grid
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllTransactionsScreen(
    expenses: List<TransactionDisplay>,
    incomes: List<TransactionDisplay>,
    totalEarnings: Long,
    onBack: () -> Unit,
    onTransactionClick: (TransactionDisplay) -> Unit = {}
) {
    var isExpensesExpanded by remember { mutableStateOf(false) }
    var isIncomeExpanded by remember { mutableStateOf(false) }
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
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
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

            // Expense Items
            val displayedExpenses = if (isExpensesExpanded) expenses else expenses.take(3)
            items(displayedExpenses) { transaction ->
                TransactionItemCard(
                    transaction = transaction,
                    amountColor = ExpenseRed,
                    onClick = { onTransactionClick(transaction) }
                )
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

            // Income Items
            val displayedIncomes = if (isIncomeExpanded) incomes else incomes.take(3)
            items(displayedIncomes) { transaction ->
                TransactionItemCard(
                    transaction = transaction,
                    amountColor = IncomeGreen,
                    onClick = { onTransactionClick(transaction) }
                )
            }

            // Bottom spacer for navigation bar
            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
fun TransactionItemCard(
    transaction: TransactionDisplay,
    amountColor: Color,
    onClick: () -> Unit
) {
    val TextPrimary = Color(0xFF1A1A2E)
    val TextSecondary = Color(0xFF6B7280)
    val IconBackground = Color(0xFFF5F5F5)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Category Icon
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(IconBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = transaction.iconResId),
                    contentDescription = transaction.category,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Name and Date
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = transaction.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = formatTransactionDate(transaction.timestamp),
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }

            // Amount
            Text(
                text = if (transaction.isExpense) {
                    "-${formatCurrency(transaction.amount)}"
                } else {
                    "+${formatCurrency(transaction.amount)}"
                },
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = amountColor
            )
        }
    }
}

private fun formatCurrency(amount: Long): String {
    val formatter = java.text.DecimalFormat("#,###")
    return "${formatter.format(amount)}đ"
}

private fun formatTransactionDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH)
    return sdf.format(Date(timestamp))
}

// Preview helper
@Composable
fun AllTransactionsScreenPreview() {
    val sampleExpenses = listOf(
        TransactionDisplay(1, "Grocery Shopping", "shopping", 30049, true, System.currentTimeMillis(), R.drawable.ic_cat_bag),
        TransactionDisplay(2, "Pay to Employees", "salary", 1240000, true, System.currentTimeMillis() - 86400000, R.drawable.ic_cat_salary),
        TransactionDisplay(3, "Health Expenditures", "health", 28000, true, System.currentTimeMillis() - 172800000, R.drawable.ic_cat_heart)
    )
    val sampleIncomes = listOf(
        TransactionDisplay(4, "Rental Income", "housing", 650000, false, System.currentTimeMillis() - 86400000, R.drawable.ic_cat_house),
        TransactionDisplay(5, "Business Income", "business", 430000, false, System.currentTimeMillis() - 172800000, R.drawable.ic_cat_chart),
        TransactionDisplay(6, "Payment from Eric", "general", 128000, false, System.currentTimeMillis() - 259200000, R.drawable.ic_cat_grid)
    )

    AllTransactionsScreen(
        expenses = sampleExpenses,
        incomes = sampleIncomes,
        totalEarnings = 1240000,
        onBack = {}
    )
}
