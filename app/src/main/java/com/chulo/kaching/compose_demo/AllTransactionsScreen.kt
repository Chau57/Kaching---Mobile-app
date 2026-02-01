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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import java.text.SimpleDateFormat
import java.util.*
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import kotlinx.coroutines.launch
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.outlined.FilterList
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
    val walletType: WalletType = WalletType.CASH,
    val isNew: Boolean = false // Flag for new transaction highlighting
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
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
    // === STATE ===
    val scope = rememberCoroutineScope()
    
    // Pager State (0=All, 1=Expense, 2=Income)
    val pagerState = rememberPagerState(pageCount = { 3 })
    
    // Filter State
    var showFilterSheet by remember { mutableStateOf(false) }
    var selectedWalletFilter by remember { mutableStateOf<WalletType?>(null) }
    var selectedCategoryFilter by remember { mutableStateOf<CategoryItem?>(null) }
    
    // Delete Confirmation
    var showDeleteDialog by remember { mutableStateOf(false) }
    var transactionToDelete by remember { mutableStateOf<TransactionDisplay?>(null) }

    // Theme Colors
    val PrimaryGreen = Color(0xFF4CAF50)
    val BackgroundColor = Color(0xFFF8F9FA)
    val TextPrimary = Color(0xFF1A1A2E)
    val TextSecondary = Color(0xFF6B7280)

    // === DATA PROCESSING ===
    // 1. Merge and Sort
    val allTransactions = remember(expenses, incomes) {
        (expenses + incomes).sortedByDescending { it.timestamp }
    }
    
    // 2. Filter Function
    fun filterTransactions(
        list: List<TransactionDisplay>, 
        wallet: WalletType?, 
        category: CategoryItem?
    ): List<TransactionDisplay> {
        return list.filter { t ->
            val walletMatch = wallet == null || t.walletType == wallet
            // Match against ID or Name (case insensitive for robust comparison)
            val categoryMatch = category == null || 
                                t.category.equals(category.id, ignoreCase = true) || 
                                t.category.equals(category.name, ignoreCase = true)
            walletMatch && categoryMatch
        }
    }

    // === UI ===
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
                ) { Text("Delete", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Modal Bottom Sheet for Advanced Filter
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = Color.White,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 30.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Filter Transactions", fontWeight = FontWeight.Bold, fontSize = 20.sp)
                    TextButton(onClick = {
                        selectedWalletFilter = null
                        selectedCategoryFilter = null
                    }) {
                        Text("Reset", color = TextSecondary)
                    }
                }
                
                Divider()
                Spacer(modifier = Modifier.height(16.dp))
                
                // Section 1: Wallet
                Text("Source", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedWalletFilter == null,
                        onClick = { selectedWalletFilter = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryGreen, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = selectedWalletFilter == WalletType.CASH,
                        onClick = { selectedWalletFilter = WalletType.CASH },
                        label = { Text("Cash") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryGreen, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = selectedWalletFilter == WalletType.DIGITAL,
                        onClick = { selectedWalletFilter = WalletType.DIGITAL },
                        label = { Text("Bank") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = PrimaryGreen, selectedLabelColor = Color.White)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                
                // Section 2: Categories (Scrollable)
                Text("Category", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                
                // We use a Box with specific height for the grid to avoid nesting errors
                Box(modifier = Modifier.height(300.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Expense Header
                        item(span = { GridItemSpan(3) }) {
                            Text("Expense", color = TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                        }
                        
                        items(expenseCategories.filter { it.id != "undefined" && it.id != "other" }) { cat ->
                            CategoryFilterChip(
                                category = cat,
                                isSelected = selectedCategoryFilter?.id == cat.id,
                                onClick = { 
                                    selectedCategoryFilter = if (selectedCategoryFilter?.id == cat.id) null else cat
                                },
                                themeColor = PrimaryGreen
                            )
                        }
                        
                        // Income Header
                        item(span = { GridItemSpan(3) }) {
                             Text("Income", color = TextSecondary, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp))
                        }
                        
                        items(incomeCategories.filter { it.id != "undefined" && it.id != "other" }) { cat ->
                             CategoryFilterChip(
                                category = cat,
                                isSelected = selectedCategoryFilter?.id == cat.id,
                                onClick = { 
                                    selectedCategoryFilter = if (selectedCategoryFilter?.id == cat.id) null else cat
                                },
                                themeColor = PrimaryGreen
                            )
                        }
                        
                        item(span = { GridItemSpan(3) }) {
                            Spacer(modifier = Modifier.height(40.dp))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Button(
                    onClick = { showFilterSheet = false },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryGreen)
                ) {
                    Text("Apply Filter", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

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
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { showFilterSheet = true }) {
                        val isFilterActive = selectedWalletFilter != null || selectedCategoryFilter != null
                        Icon(
                            imageVector = if (isFilterActive) Icons.Default.FilterList else Icons.Outlined.FilterList,
                            contentDescription = "Filter",
                            tint = if (isFilterActive) PrimaryGreen else TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Tabs
            TabRow(
                selectedTabIndex = pagerState.currentPage,
                containerColor = BackgroundColor,
                contentColor = PrimaryGreen,
                indicator = { tabPositions ->
                    TabRowDefaults.Indicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                        color = PrimaryGreen
                    )
                }
            ) {
                val tabs = listOf("All", "Expense", "Income")
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = pagerState.currentPage == index,
                        onClick = { 
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        text = { Text(title) },
                        selectedContentColor = PrimaryGreen,
                        unselectedContentColor = TextSecondary
                    )
                }
            }
            
            // Pager Content
            HorizontalPager(state = pagerState) { page ->
                val baseList = when (page) {
                    0 -> allTransactions
                    1 -> expenses.sortedByDescending { it.timestamp }
                    2 -> incomes.sortedByDescending { it.timestamp }
                    else -> emptyList()
                }
                
                val currentList = remember(baseList, selectedWalletFilter, selectedCategoryFilter) {
                    filterTransactions(baseList, selectedWalletFilter, selectedCategoryFilter)
                }
                
                val groupedList = remember(currentList) {
                    currentList.groupBy { formatGroupDate(it.timestamp) }
                }
                
                TransactionList(
                    groupedTransactions = groupedList,
                    onTransactionClick = onTransactionClick,
                    onDeleteRequest = { 
                        transactionToDelete = it
                        showDeleteDialog = true
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TransactionList(
    groupedTransactions: Map<String, List<TransactionDisplay>>,
    onTransactionClick: (TransactionDisplay) -> Unit,
    onDeleteRequest: (TransactionDisplay) -> Unit
) {
    if (groupedTransactions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No transactions found", color = Color.Gray)
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
        ) {
            groupedTransactions.forEach { (dateHeader, transactions) ->
                stickyHeader { 
                    Surface(
                        color = Color(0xFFF8F9FA),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Text(
                            text = dateHeader,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6B7280),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
                
                items(items = transactions, key = { it.id }) { transaction ->
                    val dashTrans = mapToDashboardTransaction(transaction)
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = {
                            if (it == SwipeToDismissBoxValue.EndToStart) {
                                onDeleteRequest(transaction)
                                false
                            } else { false }
                        },
                        positionalThreshold = { totalDistance -> totalDistance * 0.25f }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            val color = Color(0xFFFF1744)
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(color)
                                    .padding(horizontal = 24.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        },
                        enableDismissFromStartToEnd = false,
                        modifier = Modifier.padding(bottom = 12.dp)
                    ) {
                        SharedTransactionItem(transaction = dashTrans, onClick = { onTransactionClick(transaction) })
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryFilterChip(
    category: CategoryItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    themeColor: Color
) {
    Surface(
        color = if (isSelected) themeColor.copy(alpha = 0.1f) else Color.White,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (isSelected) themeColor else Color(0xFFEEEEEE)),
        modifier = Modifier.height(40.dp).clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Image(
                painter = painterResource(id = category.iconResId),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(category.color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = category.name,
                fontSize = 11.sp,
                color = if (isSelected) themeColor else Color.Black,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

// Helper to format date for grouping
private fun formatGroupDate(timestamp: Long): String {
    val date = Date(timestamp)
    val now = Calendar.getInstance()
    val time = Calendar.getInstance().apply { timeInMillis = timestamp }
    
    val isToday = now.get(Calendar.YEAR) == time.get(Calendar.YEAR) &&
                  now.get(Calendar.DAY_OF_YEAR) == time.get(Calendar.DAY_OF_YEAR)
                  
    val isYesterday = now.get(Calendar.YEAR) == time.get(Calendar.YEAR) &&
                      now.get(Calendar.DAY_OF_YEAR) - 1 == time.get(Calendar.DAY_OF_YEAR)
                      
    return when {
        isToday -> "Today"
        isYesterday -> "Yesterday"
        else -> SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(date)
    }
}

// Helper to map legacy TransactionDisplay to shared DashboardTransaction
private fun mapToDashboardTransaction(tx: TransactionDisplay): DashboardTransaction {
    val formatter = java.text.DecimalFormat("#,###")
    val amountStr = "${formatter.format(tx.amount)}đ"
    val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(tx.timestamp))
    
    // Resolve helper info to get color/emoji
    val catInfo = if (tx.category.equals("Balance Adjustment", ignoreCase = true)) {
        getCategoryById("balance_adjustment")
    } else {
        getCategoryById(tx.category)
    }
    
    return DashboardTransaction(
        id = tx.id,
        title = tx.name,
        amount = amountStr,
        rawAmount = tx.amount,
        date = timeStr, // Using just time for the item row
        emoji = catInfo.emoji,
        color = catInfo.color,
        isExpense = tx.isExpense,
        content = tx.name,
        category = catInfo.id, // Use resolved ID
        timestamp = tx.timestamp,
        walletType = tx.walletType,
        isNew = tx.isNew // Pass through the isNew flag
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
