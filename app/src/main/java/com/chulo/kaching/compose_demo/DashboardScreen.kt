package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
    uncategorizedCount: Int = 0,
    newTransactionsCount: Int = 0,
    onSeeAllClick: () -> Unit = {},
    onTransactionClick: (DashboardTransaction) -> Unit = {},
    onBalanceCardClick: () -> Unit = {},
    onIncomeCardClick: () -> Unit = {},
    onExpenseCardClick: () -> Unit = {},
    onUncategorizedClick: () -> Unit = {},
    onNotificationClick: () -> Unit = {}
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
                HeaderSection(
                    newTransactionsCount = newTransactionsCount,
                    onNotificationClick = onNotificationClick
                )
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
            
            // Uncategorized Transactions Alert (Moved below Income/Expense)
            if (uncategorizedCount > 0) {
                item {
                    UncategorizedAlertBanner(
                        count = uncategorizedCount,
                        onClick = onUncategorizedClick
                    )
                }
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
fun HeaderSection(
    newTransactionsCount: Int = 0,
    onNotificationClick: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var profileImageBitmap by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    
    // Dynamic greeting based on time
    var greeting by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("Good Morning,") }

    // User display name from preferences
    val displayName by com.chulo.kaching.util.UserPreferences.displayName.collectAsState()

    // Avatar URL from preferences (includes Google photo or Supabase avatar)
    val userAvatarUrl by com.chulo.kaching.util.UserPreferences.avatarUrl.collectAsState()

    // Google-linked state and photo URL
    val isGoogleLinked by com.chulo.kaching.util.UserPreferences.isGoogleLinked.collectAsState()
    val googlePhotoUrl by com.chulo.kaching.util.UserPreferences.googlePhotoUrl.collectAsState()

    // Update greeting in real-time
    LaunchedEffect(Unit) {
        while (true) {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            greeting = when {
                hour < 12 -> "Good Morning,"
                hour < 17 -> "Good Afternoon,"
                else -> "Good Evening,"
            }
            kotlinx.coroutines.delay(60000) // Check every minute
        }
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
         profileImageBitmap = com.chulo.kaching.util.ImageUtils.loadProfileImage(context)
         com.chulo.kaching.util.UserPreferences.init(context)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = greeting,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = displayName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Notification bell with badge
            Box {
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White)
                ) {
                    Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = TextPrimary)
                }
                // Badge - Circular design
                if (newTransactionsCount > 0) {
                    val badgeText = if (newTransactionsCount > 99) "99+" else newTransactionsCount.toString()
                    val badgeSize = if (newTransactionsCount > 99) 22.dp else 18.dp
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 4.dp, y = (-4).dp)
                            .size(badgeSize)
                            .background(
                                color = Color(0xFFE53935), // Red badge
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.White,
                            fontSize = if (newTransactionsCount > 99) 8.sp else 10.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = if (newTransactionsCount > 99) 8.sp else 10.sp
                        )
                    }
                }
            }
            IconButton(
                onClick = { /* TODO */ },
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
            ) {
                // Priority: Google Photo > Supabase Avatar > Local Photo > Default Icon
                when {
                    isGoogleLinked && googlePhotoUrl != null -> {
                        coil.compose.AsyncImage(
                            model = googlePhotoUrl,
                            contentDescription = "Google Profile",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    userAvatarUrl != null -> {
                        coil.compose.AsyncImage(
                            model = userAvatarUrl,
                            contentDescription = "Profile",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    profileImageBitmap != null -> {
                        androidx.compose.foundation.Image(
                            bitmap = profileImageBitmap!!,
                            contentDescription = "Profile",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Icon(Icons.Default.Person, contentDescription = "Profile", tint = TextPrimary)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceCard(balance: Long, onClick: () -> Unit = {}) {
    // 1. Premium Gradient: Deep Emerald to Teal
    val gradientColors = listOf(
        Color(0xFF0F9D58), // Google Green
        Color(0xFF00796B)  // Dark Teal
    )
    
    val formattedBalance = java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(balance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp),
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent), // Use Box for gradient
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.linearGradient(gradientColors))
        ) {
            // Decorative Circles for "Glass" effect
            Box(
                modifier = Modifier
                    .offset(x = 200.dp, y = (-50).dp)
                    .size(250.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.1f))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-50).dp, y = 50.dp)
                    .size(150.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.05f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Label + Currency Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Text(
                            text = "TOTAL BALANCE",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "My Wallet",
                            color = Color.White.copy(alpha = 0.6f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    
                    Surface(
                        color = Color.White.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                    ) {
                        Text(
                            text = "VND",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Middle: Big Balance
                Text(
                    text = "$formattedBalance",
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = Color.Black.copy(alpha = 0.1f),
                            blurRadius = 10f
                        )
                    ),
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Bottom: Action / Info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cat_balance_adjustment), // Or a wallet icon
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Tap to manage wallets",
                        color = Color.White.copy(alpha = 0.9f), // Increased visibility
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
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
            iconColor = Color(0xFF4CAF50), // Green for Up/Income
            backgroundColor = Color(0xFFE8F5E9),
            modifier = Modifier.weight(1f),
            onClick = onIncomeClick
        )
        FinanceInfoCard(
            title = "Expense",
            amount = formatter.format(expense) + "đ",
            icon = Icons.Default.ArrowDownward,
            iconColor = Color(0xFFFF5252), // Red for Down/Expense
            backgroundColor = Color(0xFFFFEBEE),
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
    backgroundColor: Color = Color.White,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp), // Slightly higher pop
        onClick = onClick
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            // Icon Bubble
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(backgroundColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge, // Uppercase-ish or bold label
                color = TextSecondary,
                fontWeight = FontWeight.Medium
            )
            
            Spacer(modifier = Modifier.height(4.dp))
            
            Text(
                text = amount,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
    }
}

// TransactionItem moved to SharedTransactionItem.kt

// Dummy Data
// DashboardTransaction moved to SharedTransactionItem.kt

fun getDummyTransactions() = listOf(
    DashboardTransaction(title = "Grocery Shopping", amount = "120,500đ", date = "Today at 10:00 AM", emoji = "🛒", color = Peach, isExpense = true),
    DashboardTransaction(title = "Salary Deposit", amount = "4,200,000đ", date = "Yesterday", emoji = "💰", color = LegacyIncome, isExpense = false),
    DashboardTransaction(title = "Netflix Subscription", amount = "150,000đ", date = "20 Jan 2024", emoji = "🎬", color = CoralPink, isExpense = true),
    DashboardTransaction(title = "Gym Membership", amount = "450,000đ", date = "18 Jan 2024", emoji = "💪", color = Mint, isExpense = true),
    DashboardTransaction(title = "Freelance Work", amount = "300,000đ", date = "15 Jan 2024", emoji = "💻", color = Lavender, isExpense = false),
)

@Composable
fun UncategorizedAlertBanner(
    count: Int,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF3E0)), // Light Orange
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFFB74D)),
                contentAlignment = Alignment.Center
            ) {
                Text("⚠️", fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "You have $count uncategorized transactions",
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFE65100),
                    fontSize = 14.sp
                )
                Text(
                    text = "Tap to categorize now",
                    color = Color(0xFFEF6C00),
                    fontSize = 12.sp
                )
            }
        }
    }
}
