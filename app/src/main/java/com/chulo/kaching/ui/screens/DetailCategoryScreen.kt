package com.chulo.kaching.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.ui.AddExpenseActivity
import com.chulo.kaching.util.UserPreferences
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.SimpleDateFormat
import java.util.*

enum class ChartPeriod(val label: String) {
    DAY("Day"),
    MONTH("Month")
}

@Suppress("UNUSED_PARAMETER") // startDate/endDate reserved for future date filtering
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailCategoryScreen(
    categoryId: String,
    repository: TransactionRepository,
    startDate: Long,
    endDate: Long,
    budgetMonthYear: String? = null, // Optional: if null, uses current month
    onBack: () -> Unit
) {
    // Handle back button press to return to AnalyticsScreen
    BackHandler { onBack() }

    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val budgetRepository = app.budgetRepository
    val scope = rememberCoroutineScope()

    val allTransactions by repository.allTransactions.collectAsState(initial = emptyList())

    // isNew tracking for highlighting
    val lastViewedTimestamp = remember { UserPreferences.getLastViewedTransactionsTimestamp(context) }
    val viewedTransactionIds by UserPreferences.viewedTransactionIds.collectAsState()

    // Budget from database - use passed month or default to current month
    // Normalize category ID to lowercase for consistent matching
    val normalizedCategoryId = categoryId.lowercase()
    val effectiveMonthYear = budgetMonthYear ?: com.chulo.kaching.data.Budget.getCurrentMonthYear()
    val budgetFlow = budgetRepository.getBudgetByCategory(normalizedCategoryId, effectiveMonthYear)
    val budget by budgetFlow.collectAsState(initial = null)
    val categoryBudget = budget?.amount

    var chartPeriod by remember { mutableStateOf(ChartPeriod.MONTH) }
    var showBudgetScreen by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    // Generate chart data based on period
    val chartData = remember(allTransactions, categoryId, chartPeriod) {
        when (chartPeriod) {
            ChartPeriod.DAY -> {
                // Last 7 days ending today
                val data = mutableListOf<Triple<String, Long, Long>>() // label, amount, timestamp
                for (i in 6 downTo 0) {
                    val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -i) }
                    val dayStart = cal.apply {
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val dayEnd = cal.apply {
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis

                    val daySpending = allTransactions
                        .filter { it.category.equals(categoryId, ignoreCase = true) &&
                                  it.timestamp in dayStart..dayEnd && it.isExpense }
                        .sumOf { it.amount }

                    val label = SimpleDateFormat("dd", Locale.getDefault()).format(Date(dayStart))
                    data.add(Triple(label, daySpending, dayStart))
                }
                data
            }
            ChartPeriod.MONTH -> {
                // Last 6 months ending this month
                val data = mutableListOf<Triple<String, Long, Long>>()
                for (i in 5 downTo 0) {
                    val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
                    val monthStart = cal.apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val monthEnd = cal.apply {
                        set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis

                    val monthSpending = allTransactions
                        .filter { it.category.equals(categoryId, ignoreCase = true) &&
                                  it.timestamp in monthStart..monthEnd && it.isExpense }
                        .sumOf { it.amount }

                    val label = "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.YEAR)}"
                    data.add(Triple(label, monthSpending, monthStart))
                }
                data
            }
        }
    }

    val maxSpending = chartData.maxOfOrNull { it.second } ?: 1L

    // Calculate Average (excluding 0)
    val nonZeroItems = chartData.filter { it.second > 0 }
    val averageSpending = if (nonZeroItems.isNotEmpty()) nonZeroItems.sumOf { it.second } / nonZeroItems.size else 0L

    // Dashed line value: Use budget if set, otherwise averageSpending
    // If average is 0 (no spending), fallback to maxCurrent to keep scale reasonable or just 0
    val dashLineValue = categoryBudget?.takeIf { it > 0 } ?: (if (averageSpending > 0) averageSpending else maxSpending)
    // For bar height calculation, we need the larger of budget or maxSpending
    val chartMaxValue = maxOf(dashLineValue, maxSpending)

    // Selected bar index - defaults to last item (current day/month)
    var selectedBarIndex by remember(chartData) { mutableStateOf(chartData.size - 1) }

    // Get selected period date range for filtering transactions
    val selectedPeriodRange = remember(chartData, selectedBarIndex, chartPeriod) {
        if (selectedBarIndex in chartData.indices) {
            val startTimestamp = chartData[selectedBarIndex].third
            val cal = Calendar.getInstance().apply { timeInMillis = startTimestamp }
            val endTimestamp = when (chartPeriod) {
                ChartPeriod.DAY -> {
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    cal.timeInMillis
                }
                ChartPeriod.MONTH -> {
                    cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    cal.set(Calendar.HOUR_OF_DAY, 23)
                    cal.set(Calendar.MINUTE, 59)
                    cal.set(Calendar.SECOND, 59)
                    cal.set(Calendar.MILLISECOND, 999)
                    cal.timeInMillis
                }
            }
            startTimestamp to endTimestamp
        } else {
            0L to 0L
        }
    }

    // Filter transactions for the selected period only
    val filteredTransactions = remember(allTransactions, categoryId, selectedPeriodRange) {
        allTransactions.filter { transaction ->
            transaction.category.equals(categoryId, ignoreCase = true) &&
            transaction.timestamp in selectedPeriodRange.first..selectedPeriodRange.second &&
            transaction.isExpense
        }.sortedByDescending { it.timestamp }
    }

    // Current period spending for summary (based on selected bar)
    val selectedPeriodSpending = if (selectedBarIndex in chartData.indices) chartData[selectedBarIndex].second else 0L

    // Monthly spending for Summary section - fixed for month, not affected by Day/Month toggle
    val currentMonthSpending = remember(allTransactions, categoryId) {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val monthStart = cal.timeInMillis

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val monthEnd = cal.timeInMillis

        allTransactions
            .filter { it.category.equals(categoryId, ignoreCase = true) &&
                      it.timestamp in monthStart..monthEnd && it.isExpense }
            .sumOf { it.amount }
    }

    val categoryInfo = getCategoryById(categoryId)

    // Generate monthly spending data for BudgetScreen chart
    val monthlySpendingData = remember(allTransactions, normalizedCategoryId) {
        val data = mutableListOf<Pair<String, Long>>()
        for (i in 5 downTo 0) {
            val cal = Calendar.getInstance().apply { add(Calendar.MONTH, -i) }
            val monthStart = cal.apply {
                set(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val monthEnd = cal.apply {
                set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis

            val monthSpending = allTransactions
                .filter { it.category.equals(normalizedCategoryId, ignoreCase = true) &&
                          it.timestamp in monthStart..monthEnd && it.isExpense }
                .sumOf { it.amount }

            val label = "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.YEAR)}"
            data.add(label to monthSpending)
        }
        data
    }

    // Delete Confirmation Dialog
    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Budget") },
            text = { Text("Are you sure you want to delete the budget for this category?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            budgetRepository.deleteBudget(categoryId)
                        }
                        showDeleteConfirmation = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) {
                    Text("Cancel")
                }
            },
            containerColor = BackgroundCard,
            titleContentColor = TextPrimary,
            textContentColor = TextSecondary
        )
    }

    // Show BudgetScreen
    if (showBudgetScreen) {
        BudgetScreen(
            categoryId = normalizedCategoryId,
            categoryName = categoryInfo.name,
            categoryColor = categoryInfo.color,
            categoryIconResId = categoryInfo.iconResId,
            monthlySpendingData = monthlySpendingData,
            existingBudget = categoryBudget, // Pass existing budget for edit mode
            onBack = { showBudgetScreen = false },
            onSave = { budgetAmount ->
                scope.launch {
                    // Wait for save to complete before navigating back
                    // Use normalized category ID for consistent matching
                    val saved = budgetRepository.saveBudget(normalizedCategoryId, budgetAmount, effectiveMonthYear)
                    if (saved) {
                        showBudgetScreen = false
                    }
                }
            }
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        categoryInfo.name,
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
            // Spending Header with Period Toggle (Switch style)
            item {
                // Get selected bar label for display
                val selectedLabel = if (selectedBarIndex in chartData.indices) chartData[selectedBarIndex].first else ""

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (chartPeriod == ChartPeriod.MONTH) "Spending month $selectedLabel"
                               else "Spending day $selectedLabel",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )

                    // Switch Toggle for Day/Month
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(24.dp))
                            .background(BackgroundGray100)
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChartPeriod.entries.forEach { period ->
                            val isSelected = chartPeriod == period
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (isSelected) Primary else Color.Transparent)
                                    .clickable {
                                        chartPeriod = period
                                        selectedBarIndex = chartData.size - 1 // Reset to current
                                    }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = period.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Bar Chart with Dashed Line
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp), 
                    colors = CardDefaults.cardColors(containerColor = BackgroundCard),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(1.dp, Color(0xFFF0F0F0))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp, bottom = 12.dp)
                    ) {
                        val maxBarHeight = 120.dp
                        val tooltipAreaHeight = 60.dp
                        val labelAreaHeight = 40.dp
                        val totalGraphHeight = maxBarHeight + tooltipAreaHeight
                        val totalHeight = totalGraphHeight + labelAreaHeight


                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(totalHeight)
                        ) {
                            // 1. Dashed Line (Background Layer) - shows budget if set, otherwise max spending
                            if (chartMaxValue > 0) {
                                // Calculate dashed line position based on dashLineValue relative to chartMaxValue
                                val dashLineRatio = dashLineValue.toFloat() / chartMaxValue
                                val dashLineBarHeight = maxBarHeight * dashLineRatio

                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight()
                                ) {
                                    // Position dashed line at the level corresponding to dashLineValue
                                    val yPos = (totalHeight - labelAreaHeight - dashLineBarHeight).toPx()
                                    drawLine(
                                        color = Expense.copy(alpha = 0.6f),
                                        start = Offset(0f, yPos),
                                        end = Offset(size.width, yPos),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f),
                                        strokeWidth = 2f
                                    )
                                }

                                // Budget/Max Spending Badge (Magenta) - Sits ABOVE the line
                                val dashLineBarHeightForBadge = maxBarHeight * dashLineRatio
                                Box(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .graphicsLayer {
                                            // Top of badge = yPos - badgeHeight(32dp) - professional gap(4dp)
                                            val yPos = (totalHeight - labelAreaHeight - dashLineBarHeightForBadge).toPx()
                                            translationY = yPos - 32.dp.toPx() - 4.dp.toPx()
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Expense)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = formatCompact(dashLineValue),
                                        fontSize = 12.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false
                                    )
                                }
                            }

                            // 2. Bars and Labels Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                chartData.forEachIndexed { index, (label, amount, _) ->
                                    val isSelected = selectedBarIndex == index
                                    val hasSpending = amount > 0
                                    
                                    // Calculate bar height relative to chartMaxValue (larger of budget or maxSpending)
                                    val barPercent = if (chartMaxValue > 0) amount.toFloat() / chartMaxValue else 0f
                                    val barHeight: androidx.compose.ui.unit.Dp = maxBarHeight * barPercent

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable { selectedBarIndex = index },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        // Tooltip Area (Above the Bar)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(totalGraphHeight - barHeight),
                                            contentAlignment = Alignment.BottomCenter
                                        ) {
                                            if (isSelected && hasSpending) {
                                                Column(
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    // Floating Badge
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(Color.White)
                                                            .border(1.5.dp, Primary, RoundedCornerShape(8.dp))
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = formatCompact(amount),
                                                            fontSize = 12.sp,
                                                            color = Primary,
                                                            fontWeight = FontWeight.Bold,
                                                            softWrap = false
                                                        )
                                                    }
                                                    
                                                    // Connector Line (Dashed)
                                                    Canvas(modifier = Modifier.height(18.dp).width(1.dp)) {
                                                        drawLine(
                                                            color = Primary,
                                                            start = Offset(0.5f, 0f),
                                                            end = Offset(0.5f, size.height),
                                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                                                            strokeWidth = 2f
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        // The Bar - Hide if zero
                                        if (hasSpending) {
                                            Box(
                                                modifier = Modifier
                                                    .padding(horizontal = 2.dp) // Added small padding between bars
                                                    .width(50.dp)
                                                    .height(barHeight)
                                                    .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                    .background(if (isSelected) Primary else Primary.copy(alpha = 0.4f))
                                            )
                                        } else {
                                            // Empty placeholder to keep spacing consistent
                                            Spacer(modifier = Modifier.padding(horizontal = 2.dp).height(0.dp).width(50.dp))
                                        }

                                        Box(
                                            modifier = Modifier.height(labelAreaHeight),
                                            contentAlignment = Alignment.TopCenter
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Spacer(modifier = Modifier.height(8.dp))

                                                // Label - adjust size/padding to avoid clipping
                                                Text(
                                                    text = label,
                                                    fontSize = 10.sp,
                                                    color = if (isSelected) Primary else TextSecondary,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(bottom = 4.dp),
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        
                        // Annotation text for Average or Budget
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        val text = if (categoryBudget != null && categoryBudget > 0L) {
                            "Spending Budget"
                        } else {
                            // Fixed values: 7 days for Day mode, 6 months for Month mode
                            if (chartPeriod == ChartPeriod.DAY) {
                                "Average of the last 7 days with spending"
                            } else {
                                "Average of the last 6 months with spending"
                            }
                        }
                        
                        // Use AnnotatedString to color the dashed line prefix
                        val annotatedText = buildAnnotatedString {
                            withStyle(style = SpanStyle(color = Expense)) {
                                append("- - ")
                            }
                            withStyle(style = SpanStyle(color = TextSecondary)) {
                                append(text)
                            }
                        }
                            
                        Text(
                            text = annotatedText,
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Summary Section
            item {
                Text(
                    text = "Summary",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
            }

            item {
                if (categoryBudget != null) {
                    // Budget set - show budget progress card (always uses monthly spending, adjusts by selected month)
                    BudgetProgressCard(
                        spent = currentMonthSpending,
                        budget = categoryBudget,
                        categoryColor = categoryInfo.color,
                        onEditBudget = { showBudgetScreen = true },
                        onDeleteBudget = { showDeleteConfirmation = true }
                    )
                } else {
                    // No budget - show normal summary with selected period spending (adjusts by Day/Month toggle)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Spent Row with badge - uses selectedPeriodSpending for categories without budget
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Spent",
                                    fontSize = 16.sp,
                                    color = TextPrimary
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(categoryInfo.color)
                                        .padding(horizontal = 12.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = formatCurrency(selectedPeriodSpending),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            HorizontalDivider(color = BackgroundGray200)

                            Spacer(modifier = Modifier.height(12.dp))

                            // Budget Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("💰", fontSize = 16.sp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "No budget set",
                                        fontSize = 14.sp,
                                        color = TextSecondary
                                    )
                                }

                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showBudgetScreen = true }
                                        .padding(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Set now",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Primary
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = ">",
                                        fontSize = 14.sp,
                                        color = Primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Transactions Section - filtered by selected bar period
            item {
                val selectedItem = if (selectedBarIndex in chartData.indices) chartData[selectedBarIndex] else null
                val headerLabel = if (selectedItem != null) {
                    if (chartPeriod == ChartPeriod.DAY) {
                        SimpleDateFormat("dd/M", Locale.getDefault()).format(Date(selectedItem.third))
                    } else {
                        selectedItem.first
                    }
                } else ""
                
                Text(
                    text = "Transactions${if (headerLabel.isNotEmpty()) " - $headerLabel" else ""}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }

            // Group filtered transactions by date
            val transactionsByDate = filteredTransactions.groupBy { transaction ->
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(transaction.timestamp))
            }

            if (filteredTransactions.isEmpty()) {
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
                            // Annotation text for Average (only if using average line)
                            Spacer(modifier = Modifier.height(12.dp))
                            
                            val text = if (categoryBudget != null && categoryBudget > 0L) {
                                "Spending Budget"
                            } else {
                                // Fixed values: 7 days for Day mode, 6 months for Month mode
                                if (chartPeriod == ChartPeriod.DAY) {
                                    "Average of the last 7 days with spending"
                                } else {
                                    "Average of the last 6 months with spending"
                                }
                            }
                                
                            Text(
                                text = text,
                                fontSize = 11.sp,
                                color = TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            } else {
                transactionsByDate.forEach { (date, transactions) ->
                    item {
                        Text(
                            text = date,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BackgroundGray100)
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }

                    items(transactions) { transaction ->
                        val isNew = transaction.timestamp > lastViewedTimestamp && transaction.id !in viewedTransactionIds
                        val dashTransaction = transaction.toDetailDashboardTransaction(isNew = isNew)
                        SharedTransactionItem(
                            transaction = dashTransaction,
                            onClick = {
                                // Mark as viewed to turn off highlight
                                UserPreferences.markTransactionAsViewed(context, transaction.id)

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
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER") // onDeleteBudget reserved for future UI implementation
@Composable
private fun BudgetProgressCard(
    spent: Long,
    budget: Long,
    categoryColor: Color,
    onEditBudget: () -> Unit,
    onDeleteBudget: () -> Unit
) {
    val progress = (spent.toFloat() / budget).coerceIn(0f, 1f)
    val remaining = budget - spent
    val isOverBudget = spent > budget

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with edit and delete options
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Budget",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Edit Button
                    Text(
                        text = "Edit",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Primary,
                        modifier = Modifier
                            .clickable { onEditBudget() }
                            .padding(end = 16.dp)
                    )
                    

                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BackgroundGray200)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isOverBudget) Expense else categoryColor)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Spent vs Budget
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Spent",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = formatCurrency(spent),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) Expense else TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Budget",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Text(
                        text = formatCurrency(budget),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Remaining or Over
            Text(
                text = if (isOverBudget) "Over budget by ${formatCurrency(spent - budget)}"
                       else "Remaining: ${formatCurrency(remaining)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = if (isOverBudget) Expense else Income,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}


// Extension to convert Transaction to DashboardTransaction for SharedTransactionItem
private fun Transaction.toDetailDashboardTransaction(isNew: Boolean = false): DashboardTransaction {
    val formatter = DecimalFormat("#,###")
    val amountStr = "${formatter.format(this.amount)}đ"
    val dateStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(this.timestamp))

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

// Format compact amount for display (without đ)
private fun formatCompact(amount: Long): String {
    val formatter = DecimalFormat("#.#")
    return when {
        amount >= 1000000 -> "${formatter.format(amount / 1000000.0)}M"
        amount >= 1000 -> "${formatter.format(amount / 1000.0)}K"
        else -> amount.toString()
    }
}

