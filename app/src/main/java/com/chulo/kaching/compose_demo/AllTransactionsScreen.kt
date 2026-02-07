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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ViewList
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.data.Transaction
import androidx.compose.ui.platform.LocalContext
import com.chulo.kaching.KachingApplication
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import java.text.DecimalFormat
import androidx.compose.ui.graphics.graphicsLayer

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
    
    // View Mode: List vs Calendar
    var isCalendarView by remember { mutableStateOf(false) }
    
    // Calendar state
    val calendar = remember { Calendar.getInstance() }
    var selectedMonth by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }
    var selectedDay by remember { mutableStateOf<Int?>(null) }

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
                    // Calendar View Toggle
                    IconButton(onClick = { isCalendarView = !isCalendarView }) {
                        Icon(
                            imageVector = if (isCalendarView) Icons.Default.ViewList else Icons.Default.DateRange,
                            contentDescription = if (isCalendarView) "List View" else "Calendar View",
                            tint = if (isCalendarView) PrimaryGreen else TextPrimary
                        )
                    }
                    // Filter (only show in list mode)
                    if (!isCalendarView) {
                        IconButton(onClick = { showFilterSheet = true }) {
                            val isFilterActive = selectedWalletFilter != null || selectedCategoryFilter != null
                            Icon(
                                imageVector = if (isFilterActive) Icons.Default.FilterList else Icons.Outlined.FilterList,
                                contentDescription = "Filter",
                                tint = if (isFilterActive) PrimaryGreen else TextPrimary
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = BackgroundColor)
            )
        },
        containerColor = BackgroundColor
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (isCalendarView) {
                // === CALENDAR VIEW ===
                val months = listOf("January", "February", "March", "April", "May", "June",
                    "July", "August", "September", "October", "November", "December")
                
                // Get transactions for selected month
                val monthTransactions = remember(allTransactions, selectedMonth, selectedYear) {
                    allTransactions.filter { transaction ->
                        val cal = Calendar.getInstance().apply { timeInMillis = transaction.timestamp }
                        cal.get(Calendar.MONTH) == selectedMonth && cal.get(Calendar.YEAR) == selectedYear
                    }
                }
                
                // Group transactions by day
                val transactionsByDay = remember(monthTransactions) {
                    monthTransactions.groupBy { transaction ->
                        val cal = Calendar.getInstance().apply { timeInMillis = transaction.timestamp }
                        cal.get(Calendar.DAY_OF_MONTH)
                    }
                }
                
                // Calculate spending/income per day
                val spendingByDay = remember(transactionsByDay) {
                    transactionsByDay.mapValues { (_, transactions) ->
                        transactions.filter { it.isExpense }.sumOf { it.amount }
                    }
                }
                val incomeByDay = remember(transactionsByDay) {
                    transactionsByDay.mapValues { (_, transactions) ->
                        transactions.filter { !it.isExpense }.sumOf { it.amount }
                    }
                }
                
                // Monthly totals
                val monthlyTotalIncome = monthTransactions.filter { !it.isExpense }.sumOf { it.amount }
                val monthlyTotalExpense = monthTransactions.filter { it.isExpense }.sumOf { it.amount }
                val monthlyDifference = monthlyTotalIncome - monthlyTotalExpense
                
                // Selected day transactions
                val selectedDayTransactions = selectedDay?.let { transactionsByDay[it] } ?: emptyList()
                
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Calendar Card
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                // Month Navigation
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = {
                                        if (selectedMonth == 0) {
                                            selectedMonth = 11
                                            selectedYear--
                                        } else {
                                            selectedMonth--
                                        }
                                        selectedDay = null
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowBack,
                                            contentDescription = "Previous Month",
                                            tint = PrimaryGreen
                                        )
                                    }
                                    
                                    Text(
                                        text = "${months[selectedMonth]} $selectedYear",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextPrimary
                                    )
                                    
                                    IconButton(onClick = {
                                        if (selectedMonth == 11) {
                                            selectedMonth = 0
                                            selectedYear++
                                        } else {
                                            selectedMonth++
                                        }
                                        selectedDay = null
                                    }) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowBack,
                                            contentDescription = "Next Month",
                                            tint = PrimaryGreen,
                                            modifier = Modifier.graphicsLayer(rotationZ = 180f)
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Monthly Summary
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text("Income", fontSize = 12.sp, color = TextSecondary)
                                        Text(formatCurrency(monthlyTotalIncome), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF43A047))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text("Expense", fontSize = 12.sp, color = TextSecondary)
                                        Text(formatCurrency(monthlyTotalExpense), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFE53935))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                        Text("Balance", fontSize = 12.sp, color = TextSecondary)
                                        Text(
                                            formatCurrency(monthlyDifference), 
                                            fontSize = 14.sp, 
                                            fontWeight = FontWeight.Bold, 
                                            color = if (monthlyDifference >= 0) Color(0xFF43A047) else Color(0xFFE53935)
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(16.dp))
                                
                                // Weekday headers
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF5F6FA), RoundedCornerShape(8.dp))
                                        .padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                                        Text(
                                            text = day,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextSecondary,
                                            modifier = Modifier.weight(1f),
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                        )
                                    }
                                }
                                
                                Spacer(modifier = Modifier.height(8.dp))
                                
                                // Calendar Grid
                                CalendarGrid(
                                    year = selectedYear,
                                    month = selectedMonth,
                                    selectedDay = selectedDay,
                                    spendingByDay = spendingByDay,
                                    incomeByDay = incomeByDay,
                                    onDaySelected = { day -> selectedDay = day }
                                )
                            }
                        }
                    }
                    
                    // Selected Day Transactions
                    if (selectedDay != null) {
                        item {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${months[selectedMonth]} $selectedDay",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${selectedDayTransactions.size} transactions",
                                            fontSize = 12.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                        
                        if (selectedDayTransactions.isNotEmpty()) {
                            items(selectedDayTransactions, key = { it.id }) { transaction ->
                                val dashTrans = mapToDashboardTransaction(transaction)
                                SharedTransactionItem(
                                    transaction = dashTrans,
                                    onClick = { onTransactionClick(transaction) }
                                )
                            }
                        } else {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("📭", fontSize = 48.sp)
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("No transactions on this day", color = TextSecondary, fontSize = 14.sp)
                                    }
                                }
                            }
                        }
                    }
                    
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            } else {
                // === LIST VIEW ===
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

// Calendar Grid Composable for AllTransactionsScreen
@Composable
private fun CalendarGrid(
    year: Int,
    month: Int,
    selectedDay: Int?,
    spendingByDay: Map<Int, Long>,
    incomeByDay: Map<Int, Long>,
    onDaySelected: (Int) -> Unit
) {
    val calendar = Calendar.getInstance().apply {
        set(year, month, 1)
    }

    val firstDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK)
    val daysInMonth = calendar.getActualMaximum(Calendar.DAY_OF_MONTH)

    // Adjust for Monday start (Calendar.MONDAY = 2)
    val startOffset = if (firstDayOfWeek == Calendar.SUNDAY) 6 else firstDayOfWeek - 2

    val totalCells = startOffset + daysInMonth
    val rows = (totalCells + 6) / 7

    // Get current day for highlighting
    val today = Calendar.getInstance()
    val isCurrentMonth = today.get(Calendar.YEAR) == year && today.get(Calendar.MONTH) == month
    val currentDay = if (isCurrentMonth) today.get(Calendar.DAY_OF_MONTH) else -1

    // Colors
    val SelectedDayColor = Color(0xFFE8F5E9)
    val PrimaryGreen = Color(0xFF4CAF50)
    val TextPrimary = Color(0xFF1A1A2E)

    // Format spending/income amount short
    fun formatSimplified(amount: Long): String {
        return if (amount >= 1000000) {
            "${DecimalFormat("#.#").format(amount / 1000000.0)}M"
        } else if (amount >= 1000) {
            "${DecimalFormat("#").format(amount / 1000)}K"
        } else {
            DecimalFormat("#,###").format(amount)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        for (row in 0 until rows) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                for (col in 0..6) {
                    val cellIndex = row * 7 + col
                    val day = cellIndex - startOffset + 1

                    if (day in 1..daysInMonth) {
                        val isSelected = day == selectedDay
                        val isToday = day == currentDay
                        val spending = spendingByDay[day] ?: 0L
                        val income = incomeByDay[day] ?: 0L
                        val hasSpending = spending > 0
                        val hasIncome = income > 0

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .border(
                                    width = 0.5.dp,
                                    color = Color(0xFFEEEEEE)
                                )
                                .background(
                                    when {
                                        isSelected -> SelectedDayColor
                                        else -> Color.White
                                    }
                                )
                                .clickable { onDaySelected(day) }
                        ) {
                            // Date number: Top Left
                            Text(
                                text = day.toString(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 4.dp, top = 2.dp)
                            )

                            // Green dot: Top Right for current day
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 4.dp, top = 4.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryGreen)
                                )
                            }

                            // Income and Expense amounts: Bottom Right
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                // Income (Green)
                                if (hasIncome) {
                                    Text(
                                        text = formatSimplified(income),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF43A047),
                                        maxLines = 1
                                    )
                                }
                                // Expense (Red)
                                if (hasSpending) {
                                    Text(
                                        text = formatSimplified(spending),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFE53935),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    } else {
                        // Empty cell
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .background(Color.White)
                        )
                    }
                }
            }
        }
    }
}
