package com.chulo.kaching.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.ui.DashboardViewModel
import com.chulo.kaching.ui.DashboardViewModelFactory
import java.text.SimpleDateFormat
import java.util.*
import com.chulo.kaching.util.UserPreferences.viewedTransactionIds

/**
 * Main Screen - Entry point with custom bottom navigation.
 */
data class BottomNavItem(
    val route: String,
    val label: String,
    val iconRes: Int,
    val isCenter: Boolean = false,
    val imageVector: androidx.compose.ui.graphics.vector.ImageVector? = null
)

@Composable
fun MainScreen(onLogout: () -> Unit = {}) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current

    val navItems = listOf(
        BottomNavItem("dashboard", "Home", R.drawable.ic_home),
        BottomNavItem("transactions", "Transactions", R.drawable.ic_calendar_month),
        BottomNavItem("smart_add", "Add transaction", 0, isCenter = true, imageVector = Icons.Default.Add),
        BottomNavItem("analytics", "Analytics", 0, imageVector = Icons.Default.PieChart),
        BottomNavItem("settings", "Settings", R.drawable.ic_settings)
    )

    // Hide bottom bar on specific screens
    val showBottomBar = currentRoute != "smart_add" 

    Scaffold(
        containerColor = Color(0xFFFAFAFA),
        bottomBar = {
            if (showBottomBar) {
                CurvedBottomNavigation(
                    items = navItems,
                    currentRoute = currentRoute,
                    onItemClick = { item ->
                        if (item.isCenter) {
                            context.startActivity(Intent(context, AddExpenseActivity::class.java))
                        } else {
                            // Standard navigation for other items
                             navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "dashboard",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("dashboard") {
                DashboardScreenWithViewModel(
                    onNavigateToAllTransactions = {
                        navController.navigate("transactions") {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToUndefined = {
                        navController.navigate("undefined_transactions")
                    },
                    onNavigateToNewTransactions = {
                        navController.navigate("new_transactions")
                    }
                )
            }
            
            composable("undefined_transactions") {
                val app = context.applicationContext as KachingApplication
                UndefinedTransactionsScreen(
                    onBack = { navController.popBackStack() },
                    repository = app.repository
                )
            }
            
            composable("new_transactions") {
                val app = context.applicationContext as KachingApplication
                val viewModel: DashboardViewModel = viewModel(
                    factory = DashboardViewModelFactory(app.repository, app.budgetRepository, app.pendingRepository)
                )
                val notifications by viewModel.notifications.collectAsState()
                val pendingTransactions = notifications
                    .filterIsInstance<DashboardViewModel.NotificationUiModel.PendingItem>()
                    .map { it.pendingTransaction }
                
                PendingTransactionsScreen(
                    pendingTransactions = pendingTransactions,
                    onApprove = { pending -> viewModel.approveTransaction(pending) },
                    onReject = { pending -> viewModel.rejectTransaction(pending) },
                    onEdit = { pending ->
                        val intent = Intent(context, AddExpenseActivity::class.java).apply {
                            putExtra(AddExpenseActivity.EXTRA_PENDING_TRANSACTION_ID, pending.id)
                        }
                        context.startActivity(intent)
                    },
                    onRejectAll = { viewModel.rejectAllTransactions() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("transactions") {
                AllTransactionsScreenWrapper(
                    onBack = { navController.navigate("dashboard") },
                    onTransactionClick = { transaction ->
                        val intent = Intent(context, AddExpenseActivity::class.java).apply {
                            putExtra(AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id.toInt())
                            putExtra(AddExpenseActivity.EXTRA_AMOUNT, transaction.rawAmount)
                            putExtra(AddExpenseActivity.EXTRA_NOTE, transaction.content)
                            putExtra(AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                            putExtra(AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                            putExtra(AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
                            putExtra(AddExpenseActivity.EXTRA_WALLET_TYPE, transaction.walletType.name)
                        }
                        context.startActivity(intent)
                    },
                    showBackButton = false,
                    onCalendarClick = { navController.navigate("calendar") }
                )
            }

            composable("calendar") {
                CalendarScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable("analytics") {
                AnalyticsScreen()
            }

            composable("settings") {
                SettingsScreen(onLogout = onLogout)
            }
            

            // Keeping smart_add just in case existing logic jumps here, though navigation button doesn't use it
            composable("smart_add") {
                SmartAddScreen(
                    onClose = { navController.popBackStack() },
                    onTransactionAdded = { content, amount ->
                         android.widget.Toast.makeText(context, "Added: $content - $amount", android.widget.Toast.LENGTH_SHORT).show()
                         navController.popBackStack()
                    }
                )
            }
        }
    }
}

@Composable
fun CurvedBottomNavigation(
    items: List<BottomNavItem>,
    currentRoute: String?,
    onItemClick: (BottomNavItem) -> Unit
) {
    val density = LocalDensity.current
    val barHeight = 80.dp 
    val fabSize = 56.dp
    val fabOffset = 30.dp 

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(barHeight + fabOffset)
    ) {
        // Background
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight)
                .shadow(elevation = 16.dp, shape = CustomBottomShape(density, fabSize.value * density.density))
                .background(Color.White, shape = CustomBottomShape(density, fabSize.value * density.density))
        )

        // Items
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(barHeight)
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { _, item ->
                if (item.isCenter) {
                     Spacer(modifier = Modifier.weight(1.5f))
                } else {
                    val isSelected = currentRoute == item.route
                    val color = if (isSelected) CoralPink else Color.Gray

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onItemClick(item) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (item.imageVector != null) {
                            Icon(
                                imageVector = item.imageVector,
                                contentDescription = item.label,
                                tint = color,
                                modifier = Modifier.size(24.dp)
                            )
                        } else {
                            Icon(
                                painter = painterResource(id = item.iconRes),
                                contentDescription = item.label,
                                tint = color,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.label,
                            color = color,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        
        // Floating Center Button
        val centerItem = items.find { it.isCenter }
        if (centerItem != null) {
             FloatingActionButton(
                onClick = { onItemClick(centerItem) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = 10.dp)
                    .size(64.dp),
                containerColor = CoralPink,
                contentColor = Color.White,
                shape = CircleShape,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
            ) {
                 if (centerItem.imageVector != null) {
                     Icon(
                         imageVector = centerItem.imageVector,
                         contentDescription = centerItem.label,
                         modifier = Modifier.size(32.dp)
                     )
                 } else {
                     Icon(
                         painter = painterResource(id = centerItem.iconRes),
                         contentDescription = centerItem.label,
                         modifier = Modifier.size(32.dp)
                     )
                 }
            }
        }
        
        // Center Text Overlay
        if (centerItem != null) {
             Text(
                 text = centerItem.label,
                 color = CoralPink,
                 fontSize = 11.sp,
                 fontWeight = FontWeight.Bold,
                 modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
             )
        }
    }
}

class CustomBottomShape(val density: Density, val holeSizePx: Float) : androidx.compose.ui.graphics.Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection,
        density: Density
    ): androidx.compose.ui.graphics.Outline {
        return androidx.compose.ui.graphics.Outline.Generic(path = Path().apply {
            val width = size.width
            val height = size.height
            
            moveTo(0f, 0f)
            
            val centerX = width / 2f
            val curveWidth = holeSizePx * 2.2f
            val curveStart = centerX - (curveWidth / 2)
            val curveEnd = centerX + (curveWidth / 2)
            
            val controlPoint1X = centerX - (curveWidth / 4)
            val controlPoint2X = centerX + (curveWidth / 4)
            
            lineTo(curveStart, 0f)
            cubicTo(
                controlPoint1X, -40f,
                controlPoint2X, -40f,
                curveEnd, 0f
            )
            
            lineTo(width, 0f)
            lineTo(width, height)
            lineTo(0f, height)
            close()
        })
    }
}

@Composable
fun AllTransactionsScreenWrapper(
    onBack: () -> Unit,
    onTransactionClick: (DashboardTransaction) -> Unit,
    showBackButton: Boolean = true,
    onCalendarClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(app.repository, app.budgetRepository, app.pendingRepository)
    )
    
    val allTransactions by viewModel.allTransactions.collectAsState()
    
    // Get isNew tracking info
    val lastViewedTimestamp = remember {
        com.chulo.kaching.util.UserPreferences.getLastViewedTransactionsTimestamp(context)
    }
    val viewedTransactionIds by com.chulo.kaching.util.UserPreferences.viewedTransactionIds.collectAsState()

    val expenses = allTransactions.filter { it.isExpense }.map { tx ->
        val isNew = tx.timestamp > lastViewedTimestamp && tx.id !in viewedTransactionIds
        tx.toDisplayModel(isNew = isNew)
    }
    val incomes = allTransactions.filter { !it.isExpense }.map { tx ->
        val isNew = tx.timestamp > lastViewedTimestamp && tx.id !in viewedTransactionIds
        tx.toDisplayModel(isNew = isNew)
    }

    val totalEarnings = incomes.sumOf { it.amount } - expenses.sumOf { it.amount }

    AllTransactionsScreen(
        expenses = expenses,
        incomes = incomes,
        totalEarnings = totalEarnings,
        onBack = onBack,
        showBackButton = showBackButton,
        onTransactionClick = { displayTx ->
            // Mark as viewed to turn off highlight
            com.chulo.kaching.util.UserPreferences.markTransactionAsViewed(context, displayTx.id)

            val dashTx = DashboardTransaction(
                id = displayTx.id.toInt(),
                title = displayTx.name,
                amount = displayTx.amount.toString(),
                rawAmount = displayTx.amount,
                date = "",
                emoji = "",
                color = Color.Black,
                isExpense = displayTx.isExpense,
                content = displayTx.name,
                category = displayTx.category,
                timestamp = displayTx.timestamp,
                walletType = displayTx.walletType,
                isNew = displayTx.isNew
            )
            onTransactionClick(dashTx)
        },
        onTransactionDelete = { displayTx ->
             // Launch delete in a scope tied to this Composable's lifecycle (or the ViewModel's if possible)
             // Using Main scope for simplicity here as we have context
             (context as? androidx.activity.ComponentActivity)?.lifecycleScope?.launch(kotlinx.coroutines.Dispatchers.IO) {
                 app.repository.deleteById(displayTx.id)
                 kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                     android.widget.Toast.makeText(context, "Transaction deleted", android.widget.Toast.LENGTH_SHORT).show()
                 }
             }
        },
        onCalendarClick = onCalendarClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreenWithViewModel(
    onNavigateToAllTransactions: () -> Unit,
    onNavigateToUndefined: () -> Unit,
    onNavigateToNewTransactions: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    
    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(app.repository, app.budgetRepository, app.pendingRepository)
    )

    val balance by viewModel.totalBalance.collectAsState()
    val cashBalance by viewModel.cashBalance.collectAsState()
    val digitalBalance by viewModel.digitalBalance.collectAsState()
    val spending by viewModel.monthlySpending.collectAsState()
    val income by viewModel.monthlyIncome.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val uncategorizedCount by viewModel.uncategorizedCount.collectAsState()
    val newTransactionsCount by viewModel.notificationCount.collectAsState()

    // Initialize the last viewed timestamp - legacy logic removed as notifications are now action-based
    LaunchedEffect(Unit) {
        com.chulo.kaching.util.UserPreferences.init(context)
    }

    // Get last viewed timestamp for isNew calculation
    val lastViewedTimestamp = remember {
        com.chulo.kaching.util.UserPreferences.getLastViewedTransactionsTimestamp(context)
    }
    val viewedTransactionIds by com.chulo.kaching.util.UserPreferences.viewedTransactionIds.collectAsState()

    val uiTransactions = recentTransactions.map { transaction ->
        val isNew = transaction.timestamp > lastViewedTimestamp && transaction.id !in viewedTransactionIds
        transaction.toDashboardTransaction(isNew = isNew)
    }

    var showWalletsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DashboardScreen(
        balance = balance,
        income = income,
        expense = spending,
        transactions = uiTransactions,
        uncategorizedCount = uncategorizedCount,
        newTransactionsCount = newTransactionsCount,
        onSeeAllClick = onNavigateToAllTransactions,
        onTransactionClick = { transaction ->
            // Mark as viewed to turn off highlight
            com.chulo.kaching.util.UserPreferences.markTransactionAsViewed(context, transaction.id)

            val intent = Intent(context, AddExpenseActivity::class.java).apply {
                putExtra(AddExpenseActivity.EXTRA_TRANSACTION_ID, transaction.id)
                putExtra(AddExpenseActivity.EXTRA_AMOUNT, transaction.rawAmount)
                putExtra(AddExpenseActivity.EXTRA_NOTE, transaction.content)
                putExtra(AddExpenseActivity.EXTRA_CATEGORY, transaction.category)
                putExtra(AddExpenseActivity.EXTRA_TIMESTAMP, transaction.timestamp)
                putExtra(AddExpenseActivity.EXTRA_IS_EXPENSE, transaction.isExpense)
                putExtra(AddExpenseActivity.EXTRA_WALLET_TYPE, transaction.walletType.name)
            }
            context.startActivity(intent)
        },
        onBalanceCardClick = { showWalletsSheet = true },
        onIncomeCardClick = { },
        onExpenseCardClick = { },
        onUncategorizedClick = onNavigateToUndefined,
        onNotificationClick = onNavigateToNewTransactions
    )
    
    if (showWalletsSheet) {
        ManageWalletsBottomSheet(
            digitalWalletBalance = digitalBalance,
            cashWalletBalance = cashBalance,
            sheetState = sheetState,
            onDismiss = { showWalletsSheet = false },
            onDigitalWalletClick = { /* No longer navigates */ },
            onCashWalletClick = { /* No longer navigates */ },
            onBalanceChange = { walletId, newBalance ->
                val type = if (walletId == "digital") WalletType.DIGITAL else WalletType.CASH
                viewModel.adjustBalance(type, newBalance)
            }
        )
    }
}

fun Transaction.toDashboardTransaction(isNew: Boolean = false): DashboardTransaction {
    val formatter = java.text.DecimalFormat("#,###")
    val amountStr = "${formatter.format(this.amount)}đ"
    val dateStr = SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale.getDefault()).format(Date(this.timestamp))
    
    val matchedCategoryInfo = if (this.category.equals("Balance Adjustment", ignoreCase = true)) {
        com.chulo.kaching.compose_demo.getCategoryById("balance_adjustment")
    } else {
        // Try to find in helper by name first, then fallback to adapter default
        val helperCategory = com.chulo.kaching.compose_demo.allCategories.values.find { it.name.equals(this.category, ignoreCase = true) }
        helperCategory
    }
    
    val color = matchedCategoryInfo?.color ?: if (this.isExpense) Expense else LegacyIncome
    
    val emoji = matchedCategoryInfo?.emoji ?: "📝"
    
    return DashboardTransaction(
        id = this.id,
        title = this.content,
        amount = amountStr,
        rawAmount = this.amount,
        date = dateStr,
        emoji = emoji,
        color = color,
        isExpense = this.isExpense,
        content = this.content,
        category = matchedCategoryInfo?.id ?: this.category,
        timestamp = this.timestamp,
        walletType = this.walletType,
        isNew = isNew
    )
}

fun Transaction.toDisplayModel(isNew: Boolean = false): TransactionDisplay {
    return TransactionDisplay(
        id = this.id,
        name = this.content,
        category = this.category,
        amount = this.amount,
        isExpense = this.isExpense,
        timestamp = this.timestamp,
        walletType = this.walletType,
        isNew = isNew
    )
}
