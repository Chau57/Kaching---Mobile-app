package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.R

@Preview(showBackground = true)
@Composable
fun DashboardPreview() {
    KachingComposeTheme {
        DashboardScreen(
            balance = 12450800L,
            income = 4200000L,
            expense = 1850000L,
            transactions = getDummyTransactions(),
            onSeeAllClick = {},
            onTransactionClick = {}
        )
    }
}

@Composable
fun DashboardScreen(
    balance: Long,
    income: Long,
    expense: Long,
    transactions: List<DashboardTransaction>,
    onSeeAllClick: () -> Unit = {},
    onTransactionClick: (DashboardTransaction) -> Unit = {},
    onBalanceCardClick: () -> Unit = {},
    onIncomeCardClick: () -> Unit = {},
    onExpenseCardClick: () -> Unit = {}
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color(0xFFFAFAFA) // Correct background from Kawaii scheme
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                HeaderSection()
            }
            item {
                BalanceCard(balance, onClick = onBalanceCardClick)
            }
            item {
                IncomeExpenseRow(
                    income = income,
                    expense = expense,
                    onIncomeClick = onIncomeCardClick,
                    onExpenseClick = onExpenseCardClick
                )
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Transactions",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    TextButton(onClick = onSeeAllClick) {
                        Text(
                            text = "SEE ALL >",
                            color = CoralPink,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            items(transactions) { transaction ->
                SharedTransactionItem(transaction, onClick = { onTransactionClick(transaction) })
            }
        }
    }
}

@Composable
fun HeaderSection() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Good Morning,",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = "Chulo User",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconButton(
                onClick = { /* TODO */ },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextPrimary)
            }
            IconButton(
                onClick = { /* TODO */ },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                Icon(Icons.Default.Person, contentDescription = "Profile", tint = TextPrimary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceCard(balance: Long, onClick: () -> Unit = {}) {
    val gradientInfo = Brush.horizontalGradient(
        colors = listOf(GradientStart, GradientEnd)
    )
    val formattedBalance = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(balance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(200.dp), // Slightly taller
        shape = RoundedCornerShape(28.dp), // Softer corners
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(gradientInfo)
                .padding(24.dp)
        ) {
            Column(
                modifier = Modifier.align(Alignment.CenterStart)
            ) {
                Text(
                    text = "TOTAL BALANCE",
                    color = TextCard.copy(alpha = 0.9f),
                    style = MaterialTheme.typography.labelMedium,
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "$formattedBalance" + "đ", // Updated dummy value
                    color = TextCard,
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Spacer(modifier = Modifier.height(16.dp))
                // Change Badge Simulation
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(TextPrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "↗ 2.4%",
                            color = TextCard,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(12.dp)),
                color = Color.White.copy(alpha = 0.2f)
            ) {
                Text(
                    text = "VND",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun IncomeExpenseRow(
    income: Long,
    expense: Long,
    onIncomeClick: () -> Unit = {},
    onExpenseClick: () -> Unit = {}
) {
    val formatter = java.text.NumberFormat.getNumberInstance(java.util.Locale.US)
    
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FinanceInfoCard(
            title = "Income",
            amount = formatter.format(income) + "đ",
            icon = Icons.Default.ArrowUpward,
            iconColor = LegacyIncome,
            modifier = Modifier.weight(1f),
            onClick = onIncomeClick
        )
        FinanceInfoCard(
            title = "Expense",
            amount = formatter.format(expense) + "đ",
            icon = Icons.Default.ArrowDownward,
            iconColor = LegacyExpense,
            modifier = Modifier.weight(1f),
            onClick = onExpenseClick
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceInfoCard(
    title: String,
    amount: String,
    icon: ImageVector,
    iconColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(iconColor.copy(alpha = 0.1f))
                    .padding(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionItem(transaction: DashboardTransaction, onClick: () -> Unit) {
    // Get category info for proper icon/color
    val categoryInfo = if (transaction.category.isNotEmpty()) {
        getCategoryById(transaction.category)
    } else null
    
    val displayColor = categoryInfo?.color ?: transaction.color
    val displayEmoji = categoryInfo?.emoji ?: transaction.emoji
    // Use mapped icon if available
    val iconResId = transaction.iconResId ?: categoryInfo?.iconResId
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(displayColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconResId != null) {
                    Icon(
                        painter = painterResource(id = iconResId),
                        contentDescription = null,
                        tint = displayColor,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = displayEmoji,
                        fontSize = 20.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = transaction.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            
            Text(
                text = (if (transaction.isExpense) "- " else "+ ") + transaction.amount,
                color = if (transaction.isExpense) Expense else Income,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

// Dummy Data
data class DashboardTransaction(
    val id: Int = 0,
    val title: String,
    val amount: String,
    val rawAmount: Long = 0L, // Added for passing to Edit Screen
    val date: String,
    val emoji: String,
    val color: Color,
    val isExpense: Boolean,
    
    val content: String = "",
    val category: String = "",
    val timestamp: Long = 0L,
    val iconResId: Int? = null // New field
)

fun getDummyTransactions() = listOf(
    DashboardTransaction(title = "Grocery Shopping", amount = "120,500đ", date = "Today at 10:00 AM", emoji = "🛒", color = Peach, isExpense = true),
    DashboardTransaction(title = "Salary Deposit", amount = "4,200,000đ", date = "Yesterday", emoji = "💰", color = LegacyIncome, isExpense = false),
    DashboardTransaction(title = "Netflix Subscription", amount = "150,000đ", date = "20 Jan 2024", emoji = "🎬", color = CoralPink, isExpense = true),
    DashboardTransaction(title = "Gym Membership", amount = "450,000đ", date = "18 Jan 2024", emoji = "💪", color = Mint, isExpense = true),
    DashboardTransaction(title = "Freelance Work", amount = "300,000đ", date = "15 Jan 2024", emoji = "💻", color = Lavender, isExpense = false),
)
