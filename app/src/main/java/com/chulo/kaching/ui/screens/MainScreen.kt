package com.chulo.kaching.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.ui.DashboardViewModel
import com.chulo.kaching.ui.DashboardViewModelFactory
import com.chulo.kaching.ui.VoiceInputActivity
import java.text.SimpleDateFormat
import java.util.*

/**
 * Main Screen - Entry point with bottom navigation.
 * Uses original drawable icons to match legacy design.
 */

data class NavItem(
    val route: String,
    val label: String,
    val iconRes: Int,
    val isSpecial: Boolean = false
)

@Composable
fun MainScreen() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current
    
    // Define nav items matching the old menu
    val navItems = listOf(
        NavItem("dashboard", "Home", R.drawable.ic_home),
        NavItem("smart_add", "Smart Add", R.drawable.ic_sparkle, isSpecial = true),
        NavItem("analytics", "Analytics", R.drawable.ic_analytics),
        NavItem("settings", "Settings", R.drawable.ic_settings)
    )

    val showBottomBar = currentRoute != "smart_add"

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 4.dp
                ) {
                    navItems.forEach { item ->
                        val selected = currentRoute == item.route
                        
                        // Colors for better contrast
                        val unselectedColor = Color(0xFF9E9E9E) // Darker gray
                        val selectedColor = CoralPink // Primary pink
                        
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    painter = painterResource(id = item.iconRes),
                                    contentDescription = item.label,
                                    tint = when {
                                        item.isSpecial -> Lavender // Purple for Smart Add
                                        selected -> selectedColor
                                        else -> unselectedColor
                                    }
                                )
                            },
                            label = { 
                                Text(
                                    item.label,
                                    fontWeight = if (selected && !item.isSpecial) FontWeight.SemiBold else FontWeight.Normal,
                                    color = when {
                                        item.isSpecial -> Lavender
                                        selected -> selectedColor
                                        else -> unselectedColor
                                    }
                                ) 
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = selectedColor,
                                unselectedIconColor = unselectedColor,
                                selectedTextColor = selectedColor,
                                unselectedTextColor = unselectedColor,
                                indicatorColor = CoralPinkLight.copy(alpha = 0.3f)
                            )
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (currentRoute == "dashboard") {
                FloatingActionButton(
                    onClick = { context.startActivity(Intent(context, AddExpenseActivity::class.java)) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White,
                    shape = CircleShape
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add")
                }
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
                    onNavigateToWallet = { type ->
                        navController.navigate("wallet_details/${type.name}")
                    }
                )
            }
            composable(
                route = "wallet_details/{type}",
                arguments = listOf(androidx.navigation.navArgument("type") { type = androidx.navigation.NavType.StringType })
            ) { backStackEntry ->
                val typeStr = backStackEntry.arguments?.getString("type") ?: "CASH"
                val type = try { WalletType.valueOf(typeStr) } catch(e: Exception) { WalletType.CASH }
                // Hide bottom bar for this screen if desired, or keep it. user didn't specify.
                // Assuming full screen.
                WalletDetailsScreen(
                    walletType = type,
                    onBack = { navController.popBackStack() },
                    onEditBalance = {} // Handled internally by Dialog
                )
            }
            composable("smart_add") {
                SmartAddScreen(
                    onClose = { navController.popBackStack() },
                    onTransactionAdded = { content, amount ->
                        // Show toast and return to dashboard
                        android.widget.Toast.makeText(context, "Added: $content - $amount", android.widget.Toast.LENGTH_SHORT).show()
                        navController.popBackStack()
                    }
                )
            }
            composable("analytics") {
                AnalyticsScreen()
            }
            composable("settings") {
                SettingsScreen()
            }
        }
    }
}

/**
 * Dashboard wrapper that connects ViewModel to the existing DashboardScreen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreenWithViewModel(
    onNavigateToWallet: (WalletType) -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    
    val viewModel: DashboardViewModel = viewModel(
        factory = DashboardViewModelFactory(app.repository)
    )

    val balance by viewModel.totalBalance.collectAsState()
    val cashBalance by viewModel.cashBalance.collectAsState()
    val digitalBalance by viewModel.digitalBalance.collectAsState()
    val spending by viewModel.monthlySpending.collectAsState()
    val income by viewModel.monthlyIncome.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    
    // Income is now real, correct income.
    // However, if "balance" is meant to be total checking account balance, it's fine.
    // If "income" + "expense" logic was used to estimate something else, we replace it.
    // The previous code had `val income = balance + spending`. This was a rough guess or placeholder.
    // Now we use the real income.
    
    val uiTransactions = recentTransactions.map { it.toDashboardTransaction() }

    // State for ManageWalletsBottomSheet
    var showWalletsSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Reuse existing DashboardScreen from compose_demo
    DashboardScreen(
        balance = balance,
        income = income,
        expense = spending,
        transactions = uiTransactions,
        onSeeAllClick = { 
            context.startActivity(Intent(context, AllTransactionsActivity::class.java))
        },
        onTransactionClick = { transaction ->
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
        onIncomeCardClick = { /* Do nothing or navigate to analytics */ },
        onExpenseCardClick = { /* Do nothing or navigate to analytics */ }
    )
    
    // ManageWalletsBottomSheet
    if (showWalletsSheet) {
        ManageWalletsBottomSheet(
            digitalWalletBalance = digitalBalance,
            cashWalletBalance = cashBalance,
            sheetState = sheetState,
            onDismiss = { showWalletsSheet = false },
            onDigitalWalletClick = {
                showWalletsSheet = false
                onNavigateToWallet(WalletType.DIGITAL)
            },
            onCashWalletClick = {
                showWalletsSheet = false
                onNavigateToWallet(WalletType.CASH)
            },
            onDigitalWalletEdit = {
                // Same behavior as click for now, goes to details where edit is possible
                showWalletsSheet = false
                onNavigateToWallet(WalletType.DIGITAL)
            },
            onCashWalletEdit = {
                showWalletsSheet = false
                onNavigateToWallet(WalletType.CASH)
            }
        )
    }
}

// Extension to map Transaction to DashboardTransaction (from compose_demo)
fun Transaction.toDashboardTransaction(): DashboardTransaction {
    val formatter = java.text.DecimalFormat("#,###")
    val amountStr = "${formatter.format(this.amount)}đ"
    val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(this.timestamp))
    
    // Find category from global adapter list by name to get correct icon/color
    val matchedCategory = com.chulo.kaching.adapters.CategoryGridAdapter.DEFAULT_CATEGORIES.find { 
        it.name.equals(this.category, ignoreCase = true) 
    }
    
    val color = if (matchedCategory != null) {
        try {
            Color(android.graphics.Color.parseColor(matchedCategory.colorHex))
        } catch (e: Exception) {
            if (this.isExpense) Expense else LegacyIncome
        }
    } else {
        if (this.isExpense) Expense else LegacyIncome
    }
    
    val emoji = matchedCategory?.emoji ?: "📝"
    val iconResId = matchedCategory?.iconResId
    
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
        category = this.category,
        timestamp = this.timestamp,
        walletType = this.walletType
        iconResId = iconResId
    )
}
