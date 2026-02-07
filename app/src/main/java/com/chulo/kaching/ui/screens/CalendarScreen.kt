package com.chulo.kaching.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.util.UserPreferences
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    onBack: () -> Unit
) {
    // Handle back button press to return to AnalyticsScreen
    BackHandler { onBack() }

    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val repository = app.repository

    val allTransactions by repository.allTransactions.collectAsState(initial = emptyList())

    // isNew tracking for highlighting
    val lastViewedTimestamp = remember { UserPreferences.getLastViewedTransactionsTimestamp(context) }
    val viewedTransactionIds by UserPreferences.viewedTransactionIds.collectAsState()

    // Calendar state
    val calendar = remember { Calendar.getInstance() }
    var selectedMonth by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }
    var selectedDay by remember { mutableStateOf<Int?>(calendar.get(Calendar.DAY_OF_MONTH)) }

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

    // Calculate spending per day
    val spendingByDay = remember(transactionsByDay) {
        transactionsByDay.mapValues { (_, transactions) ->
            transactions.filter { it.isExpense }.sumOf { it.amount }
        }
    }

    // Calculate income per day
    val incomeByDay = remember(transactionsByDay) {
        transactionsByDay.mapValues { (_, transactions) ->
            transactions.filter { !it.isExpense }.sumOf { it.amount }
        }
    }

    // Calculate monthly totals
    val monthlyTotalIncome = remember(monthTransactions) {
        monthTransactions.filter { !it.isExpense }.sumOf { it.amount }
    }

    val monthlyTotalExpense = remember(monthTransactions) {
        monthTransactions.filter { it.isExpense }.sumOf { it.amount }
    }

    val monthlyDifference = monthlyTotalIncome - monthlyTotalExpense

    // Get transactions for selected day
    val selectedDayTransactions = remember(transactionsByDay, selectedDay) {
        selectedDay?.let { transactionsByDay[it] } ?: emptyList()
    }

    // Calculate total spending for selected day
    val selectedDayTotal = remember(selectedDayTransactions) {
        selectedDayTransactions.filter { it.isExpense }.sumOf { it.amount }
    }

    // Calculate total income for selected day
    val selectedDayIncome = remember(selectedDayTransactions) {
        selectedDayTransactions.filter { !it.isExpense }.sumOf { it.amount }
    }

    // Light purple color for selected day
    val SelectedDayColor = Color(0xFFE1BEE7)

    // Specific colors for Calendar Summary based on design
    val SummaryIncomeColor = Color(0xFF007AFF) // Blue
    val SummaryExpenseColor = TextPrimary      // Black/Dark
    val SummaryBalanceColor = Color(0xFFFF3B30) // Orange/Red

    val months = listOf("January", "February", "March", "April", "May", "June",
                        "July", "August", "September", "October", "November", "December")

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "Calendar",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = TextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundPrimary
                )
            )
        },
        containerColor = BackgroundPrimary
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Month Navigation
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = BackgroundCard),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Monthly Summary: Total Income, Total Expense, Difference
                        // Placed at the top as per design intent (though typical calendar has nav first, the design snippet suggests summary is prominent)
                        // Actually, looking at the layout, nav is usually inside or above. The provided code had nav then summary. I will keep nav then summary but style summary better.
                        
                        // Month/Year Header
                        // Wait, looking at the image "Total thu" is ABOVE the calendar.
                        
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
                                    Icons.Default.ChevronLeft,
                                    contentDescription = "Previous Month",
                                    tint = Primary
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
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Next Month",
                                    tint = Primary
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(16.dp))

                        // Monthly Summary Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween // Spread them out
                        ) {
                            // Total Income
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Income",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = formatCurrency(monthlyTotalIncome),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SummaryIncomeColor 
                                )
                            }

                            // Total Expense
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Total Expense",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = formatCurrency(monthlyTotalExpense),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = SummaryExpenseColor
                                )
                            }

                            // Difference
                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Difference",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = formatCurrency(monthlyDifference), // Show sign
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Weekday headers
                        // In design, these seem to have a light background bar?
                        // "T2 T3 T4..." with a light gray bg.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF5F6FA), RoundedCornerShape(8.dp)) // Light background for header
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                                Text(
                                    text = day,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextSecondary.copy(alpha = 0.6f),
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center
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
                            selectedDayColor = SelectedDayColor,
                            onDaySelected = { day -> selectedDay = day }
                        )
                    }
                }
            }

            // Selected Day Summary
            if (selectedDay != null) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SelectedDayColor.copy(alpha = 0.3f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Day $selectedDay Summary",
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

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                // Income
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Income",
                                        fontSize = 12.sp,
                                        color = Income
                                    )
                                    Text(
                                        text = formatCurrency(selectedDayIncome),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SummaryIncomeColor // Use blue for consistency with header? Or Green? Summary used blue.
                                        // Let's stick to the cell colors for day details?
                                        // Actually, let's keep it consistence with header for "Summary" sections.
                                    )
                                }

                                // Expense
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Expense",
                                        fontSize = 12.sp,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = formatCurrency(selectedDayTotal),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SummaryExpenseColor
                                    )
                                }
                            }
                        }
                    }
                }

                // Transaction list for selected day
                if (selectedDayTransactions.isNotEmpty()) {
                    item {
                        Text(
                            text = "Transactions on ${months[selectedMonth]} $selectedDay",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }

                    items(selectedDayTransactions) { transaction ->
                        val isNew = transaction.timestamp > lastViewedTimestamp && transaction.id !in viewedTransactionIds
                        val dashTransaction = transaction.toCalendarDashboardTransaction(isNew = isNew)
                        SharedTransactionItem(
                            transaction = dashTransaction,
                            onClick = {
                                // Mark as viewed to turn off highlight
                                UserPreferences.markTransactionAsViewed(context, transaction.id)

                                // Open AddExpenseActivity for editing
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
                } else {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📭", fontSize = 48.sp)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No transactions on this day",
                                    color = TextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun CalendarGrid(
    year: Int,
    month: Int,
    selectedDay: Int?,
    spendingByDay: Map<Int, Long>,
    incomeByDay: Map<Int, Long>,
    selectedDayColor: Color,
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

    // Format spending/income amount short (35K, 12K)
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
                                .aspectRatio(1f) // Square cells as per design
                                .border(
                                    width = 0.5.dp, // Thinner border
                                    color = Color(0xFFEEEEEE) // Very light border
                                )
                                .background(
                                    when {
                                        isSelected -> selectedDayColor
                                        else -> Color.White
                                    }
                                )
                                .clickable { onDaySelected(day) }
                        ) {
                            // Date number: Top Left, Black, Bold
                            Text(
                                text = day.toString(),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(start = 4.dp, top = 2.dp)
                            )

                            // Red dot: Top Right, only for current day
                            if (isToday) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 4.dp, top = 4.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color.Red)
                                )
                            }

                            // Income and Expense amounts: Bottom Right, fixed position
                            Text(
                                text = buildAnnotatedString {
                                    if (hasIncome) {
                                        withStyle(SpanStyle(color = Income)) {
                                            append(formatSimplified(income))
                                        }
                                    }
                                    if (hasIncome && hasSpending) {
                                        append("\n")
                                    }
                                    if (hasSpending) {
                                        withStyle(SpanStyle(color = Expense)) {
                                            append(formatSimplified(spending))
                                        }
                                    }
                                },
                                fontSize = 9.sp,
                                lineHeight = 9.sp, // Tighter line height
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 2.dp, bottom = 2.dp)
                            )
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

// Extension to convert Transaction to DashboardTransaction for SharedTransactionItem
private fun Transaction.toCalendarDashboardTransaction(isNew: Boolean = false): DashboardTransaction {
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
        walletType = this.walletType,
        isNew = isNew
    )
}

