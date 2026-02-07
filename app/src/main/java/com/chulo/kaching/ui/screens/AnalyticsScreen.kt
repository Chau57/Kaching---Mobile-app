package com.chulo.kaching.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.CategoryTotal
import com.chulo.kaching.ui.AnalyticsViewModel
import com.chulo.kaching.ui.AnalyticsViewModelFactory
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.sqrt
import java.util.*
import java.text.SimpleDateFormat
import java.text.DecimalFormat
import java.util.Locale
import androidx.core.graphics.toColorInt
import com.chulo.kaching.compose_demo.getCategoryById

enum class ReportPeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Custom")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnalyticsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val repository = app.repository
    val budgetRepository = app.budgetRepository

    val viewModel: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModelFactory(repository)
    )

    val categoryTotals by viewModel.categoryTotals.collectAsState()
    val allBudgets by budgetRepository.allBudgets.collectAsState(initial = emptyList())

    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTH) }
    val calendar = remember { Calendar.getInstance() }
    var selectedDay by remember { mutableStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }
    var selectedWeek by remember { mutableStateOf(calendar.get(Calendar.WEEK_OF_YEAR)) }
    var selectedMonth by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }

    // Custom Week: 7 Days from Selected Date
    var weekStartMillis by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            // Default to Monday of current week if desired, or just today
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        }.timeInMillis)
    }

    var customStartMillis by remember {
        mutableStateOf(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -30) }.timeInMillis)
    }
    var customEndMillis by remember {
        mutableStateOf(System.currentTimeMillis())
    }

    // Trigger filter update when selection changes
    LaunchedEffect(selectedPeriod, selectedDay, selectedWeek, selectedMonth, selectedYear, customStartMillis, customEndMillis, weekStartMillis) {
        val (start, end) = when (selectedPeriod) {
            ReportPeriod.DAY -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                s to cal.timeInMillis
            }
            ReportPeriod.WEEK -> {
                // Arbitrary 7-Day Week from weekStartMillis
                val s = weekStartMillis
                val cal = Calendar.getInstance().apply { timeInMillis = s }
                cal.add(Calendar.DAY_OF_YEAR, 6)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                s to cal.timeInMillis
            }
            ReportPeriod.MONTH -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, selectedMonth, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                cal.add(Calendar.MILLISECOND, -1)
                s to cal.timeInMillis
            }
            ReportPeriod.YEAR -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, Calendar.JANUARY, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.set(selectedYear, Calendar.DECEMBER, 31, 23, 59, 59)
                s to cal.timeInMillis
            }

            ReportPeriod.CUSTOM -> customStartMillis to customEndMillis
        }
        viewModel.setDateRange(start, end)
    }

    var selectedCategory by remember { mutableStateOf<String?>(null) }

    var showUndefinedScreen by remember { mutableStateOf(false) }

    var showDetailCategoryScreen by remember { mutableStateOf<String?>(null) }
    
    // Tab state - Hoisted to survive navigation
    val pagerState = rememberPagerState(pageCount = { 2 })

    // State for showing BudgetScreen directly from "Set now" button
    var showBudgetScreenFor by remember { mutableStateOf<String?>(null) }

    // Compute current date range for DetailCategoryScreen
    val currentDateRange = remember(selectedPeriod, selectedDay, selectedMonth, selectedYear, weekStartMillis, customStartMillis, customEndMillis) {
        when (selectedPeriod) {
            ReportPeriod.DAY -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, selectedMonth, selectedDay, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                s to cal.timeInMillis
            }
            ReportPeriod.WEEK -> {
                val s = weekStartMillis
                val cal = Calendar.getInstance().apply { timeInMillis = s }
                cal.add(Calendar.DAY_OF_YEAR, 6)
                cal.set(Calendar.HOUR_OF_DAY, 23)
                cal.set(Calendar.MINUTE, 59)
                cal.set(Calendar.SECOND, 59)
                cal.set(Calendar.MILLISECOND, 999)
                s to cal.timeInMillis
            }
            ReportPeriod.MONTH -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, selectedMonth, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.add(Calendar.MONTH, 1)
                cal.add(Calendar.MILLISECOND, -1)
                s to cal.timeInMillis
            }
            ReportPeriod.YEAR -> {
                val cal = Calendar.getInstance()
                cal.set(selectedYear, Calendar.JANUARY, 1, 0, 0, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val s = cal.timeInMillis
                cal.set(selectedYear, Calendar.DECEMBER, 31, 23, 59, 59)
                s to cal.timeInMillis
            }
            ReportPeriod.CUSTOM -> customStartMillis to customEndMillis
        }
    }

    // Show BudgetScreen directly for setting budget
    if (showBudgetScreenFor != null && showBudgetScreenFor != "new_budget") {
        val rawCategoryId = showBudgetScreenFor!!
        val isTotalBudget = rawCategoryId == com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
        // Normalize category ID to lowercase for consistent matching (except for special Total Budget)
        val categoryId = if (isTotalBudget) rawCategoryId else rawCategoryId.lowercase()
        val categoryInfo = if (isTotalBudget) {
            // Create a virtual category info for Total Budget
            CategoryInfo(
                id = com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY,
                name = "Total Budget",
                emoji = "∑",
                color = Primary,
                iconResId = com.chulo.kaching.R.drawable.ic_cat_chart
            )
        } else {
            getCategoryById(categoryId)
        }
        val scope = rememberCoroutineScope()
        val budgetMonthYear = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)

        // Get all transactions and budget for this category
        val allTransactions by repository.allTransactions.collectAsState(initial = emptyList())
        val budgetFlow = budgetRepository.getBudgetByCategory(categoryId, budgetMonthYear)
        val budget by budgetFlow.collectAsState(initial = null)

        // Generate monthly spending data for BudgetScreen chart
        // Generate monthly spending data for BudgetScreen chart
        // For Total Budget: include ALL expenses; for category: filter by category
        val monthlySpendingData = remember(allTransactions, categoryId, isTotalBudget) {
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

                val monthSpending = if (isTotalBudget) {
                    // Total Budget: sum ALL expenses
                    allTransactions
                        .filter { it.timestamp in monthStart..monthEnd && it.isExpense }
                        .sumOf { it.amount }
                } else {
                    // Category budget: filter by category
                    allTransactions
                        .filter { it.category.equals(categoryId, ignoreCase = true) &&
                                  it.timestamp in monthStart..monthEnd && it.isExpense }
                        .sumOf { it.amount }
                }

                val label = "${cal.get(Calendar.MONTH) + 1}/${cal.get(Calendar.YEAR)}"
                data.add(label to monthSpending)
            }
            data
        }

        BudgetScreen(
            categoryId = categoryId,
            categoryName = categoryInfo.name,
            categoryColor = categoryInfo.color,
            categoryIconResId = categoryInfo.iconResId,
            monthlySpendingData = monthlySpendingData,
            existingBudget = budget?.amount,
            onBack = { showBudgetScreenFor = null },
            onSave = { budgetAmount ->
                scope.launch {
                    // Wait for save to complete before navigating back
                    val saved = budgetRepository.saveBudget(categoryId, budgetAmount, budgetMonthYear)
                    if (saved) {
                        showBudgetScreenFor = null
                    }
                }
            }
        )
        return
    }

    // State for new budget dialog
    var showNewBudgetDialog by remember { mutableStateOf(false) }

    // Handle new_budget trigger
    if (showBudgetScreenFor == "new_budget") {
        showNewBudgetDialog = true
        showBudgetScreenFor = null
    }

    // Show new budget dialog with category picker
    if (showNewBudgetDialog) {
        val monthNames = listOf("January", "February", "March", "April", "May", "June",
                                "July", "August", "September", "October", "November", "December")

        // Compute budgeted categories for the selected month
        val dialogMonthYear = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
        val dialogMonthlyBudgets = allBudgets.filter {
            it.monthYear == dialogMonthYear &&
            it.category != com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
        }
        val dialogBudgetedCategoryIds = dialogMonthlyBudgets.map { it.category }.toSet()
        val dialogHasTotalBudget = allBudgets.any {
            it.monthYear == dialogMonthYear &&
            it.category == com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
        }

        NewBudgetDialog(
            monthName = "${monthNames[selectedMonth]} $selectedYear",
            budgetedCategoryIds = dialogBudgetedCategoryIds,
            hasTotalBudget = dialogHasTotalBudget,
            onDismiss = { showNewBudgetDialog = false },
            onCategorySelected = { categoryId ->
                // Navigate to BudgetScreen for this category
                showBudgetScreenFor = categoryId
                showNewBudgetDialog = false
            }
        )
    }
    if (showDetailCategoryScreen != null) {
        // Pass the selected month for budget context
        val detailBudgetMonthYear = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
        DetailCategoryScreen(
            categoryId = showDetailCategoryScreen!!,
            repository = repository,
            startDate = currentDateRange.first,
            endDate = currentDateRange.second,
            budgetMonthYear = detailBudgetMonthYear,
            onBack = { showDetailCategoryScreen = null }
        )
        return
    }

    if (showUndefinedScreen) {
        UndefinedTransactionsScreen(
            onBack = { showUndefinedScreen = false },
            repository = repository
        )
        return
    }

    // Merge General into Undefined Logic
    val processedCategoryTotals = remember(categoryTotals) {
        val undefinedList = categoryTotals.filter { it.category == "undefined" || it.category == "general" }
        val rest = categoryTotals.filter { it.category != "undefined" && it.category != "general" }

        val mergedUndefined = if (undefinedList.isNotEmpty()) {
            val total = undefinedList.sumOf { it.total }
            val count = undefinedList.sumOf { it.count }
            CategoryTotal("undefined", total, count)
        } else null

        val result = rest.toMutableList()
        if (mergedUndefined != null) {
             result.add(mergedUndefined)
        }
        result.sortedByDescending { it.total }
    }

    // Recalculate spending based on processed list to ensure consistency
    val displayedSpending = processedCategoryTotals.sumOf { it.total }

    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun",
                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    // Dynamic date text based on period
    val currentDateText = when (selectedPeriod) {
        ReportPeriod.DAY -> {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, selectedYear)
                set(Calendar.MONTH, selectedMonth)
                set(Calendar.DAY_OF_MONTH, selectedDay)
            }
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(cal.time)
        }
        ReportPeriod.WEEK -> {
            // Display range: Start - End
            val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
            val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH)
            val startText = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 6)
            val endText = sdf.format(cal.time)
            "$startText - $endText"
        }
        ReportPeriod.MONTH -> "${months[selectedMonth]} $selectedYear"
        ReportPeriod.YEAR -> "$selectedYear"
        ReportPeriod.CUSTOM -> {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            "${sdf.format(customStartMillis)} - ${sdf.format(customEndMillis)}"
        }
    }

    // Chart colors removed - using category-specific colors instead

    // Tab state
    val scope = rememberCoroutineScope()
    val tabs = listOf("Report", "Budgets")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
    ) {
        // ============== HEADER ==============
        Text(
            text = "Analytics",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp, bottom = 16.dp)
        )

        // ============== TAB ROW ==============
        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = BackgroundPrimary,
            contentColor = Primary,
            indicator = { tabPositions ->
                TabRowDefaults.Indicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                    color = Primary
                )
            }
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    selectedContentColor = Primary,
                    unselectedContentColor = TextSecondary
                )
            }
        }

        // ============== PAGER CONTENT ==============
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                // ============== CHARTS TAB ==============
                0 -> LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    contentPadding = PaddingValues(top = 16.dp, bottom = 80.dp)
                ) {
                    // Period Selector
                    item {
                        ReportPeriodSelector(
                            selectedPeriod = selectedPeriod,
                            onPeriodChange = { selectedPeriod = it },
                            currentDateText = currentDateText,
                            currentMonth = selectedMonth,
                            currentYear = selectedYear,
                            currentWeek = selectedWeek,
                            currentDay = selectedDay,
                            onDateSelected = { day, week, month, year ->
                                selectedDay = day
                                selectedWeek = week
                                selectedMonth = month
                                selectedYear = year
                            },
                            onPrevious = {
                                when (selectedPeriod) {
                                    ReportPeriod.DAY -> {
                                        val cal = Calendar.getInstance().apply {
                                            set(Calendar.YEAR, selectedYear)
                                            set(Calendar.MONTH, selectedMonth)
                                            set(Calendar.DAY_OF_MONTH, selectedDay)
                                            add(Calendar.DAY_OF_MONTH, -1)
                                        }
                                        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
                                        selectedMonth = cal.get(Calendar.MONTH)
                                        selectedYear = cal.get(Calendar.YEAR)
                                    }
                                    ReportPeriod.WEEK -> {
                                        val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
                                        cal.add(Calendar.DAY_OF_YEAR, -7)
                                        weekStartMillis = cal.timeInMillis
                                    }
                                    ReportPeriod.MONTH -> {
                                        if (selectedMonth == 0) {
                                            selectedMonth = 11
                                            selectedYear--
                                        } else selectedMonth--
                                    }
                                    ReportPeriod.YEAR -> selectedYear--
                                    ReportPeriod.CUSTOM -> { /* Open date picker */ }
                                }
                            },
                            onNext = {
                                when (selectedPeriod) {
                                    ReportPeriod.DAY -> {
                                        val cal = Calendar.getInstance().apply {
                                            set(Calendar.YEAR, selectedYear)
                                            set(Calendar.MONTH, selectedMonth)
                                            set(Calendar.DAY_OF_MONTH, selectedDay)
                                            add(Calendar.DAY_OF_MONTH, 1)
                                        }
                                        selectedDay = cal.get(Calendar.DAY_OF_MONTH)
                                        selectedMonth = cal.get(Calendar.MONTH)
                                        selectedYear = cal.get(Calendar.YEAR)
                                    }
                                    ReportPeriod.WEEK -> {
                                        val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
                                        cal.add(Calendar.DAY_OF_YEAR, 7)
                                        weekStartMillis = cal.timeInMillis
                                    }
                                    ReportPeriod.MONTH -> {
                                        if (selectedMonth == 11) {
                                            selectedMonth = 0
                                            selectedYear++
                                        } else selectedMonth++
                                    }
                                    ReportPeriod.YEAR -> selectedYear++
                                    ReportPeriod.CUSTOM -> { /* Open date picker */ }
                                }
                            },
                            customStart = customStartMillis,
                            customEnd = customEndMillis,
                            onCustomRangeChange = { start, end ->
                                customStartMillis = start
                                customEndMillis = end
                            },
                            weekStart = weekStartMillis,
                            onWeekStartChange = { weekStartMillis = it }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(24.dp)) }

                    // Donut Chart
                    item {
                        DonutChartCard(
                            totalAmount = displayedSpending,
                            categoryTotals = processedCategoryTotals,
                            selectedCategory = selectedCategory,
                            onCategorySelected = { selectedCategory = it }
                        )
                    }

                    item { Spacer(modifier = Modifier.height(16.dp)) }

                    // Category List
                    if (processedCategoryTotals.isEmpty()) {
                        item {
                            EmptyBreakdownState()
                        }
                    } else {
                        itemsIndexed(processedCategoryTotals) { index, category ->
                            CategoryBreakdownItem(
                                category = category,
                                isSelected = category.category == selectedCategory,
                                onClick = { showDetailCategoryScreen = category.category },
                                showDivider = index < processedCategoryTotals.size - 1
                            )
                        }
                    }
                }

                // ============== BUDGETS TAB ==============
                1 -> Box(modifier = Modifier.fillMaxSize()) {
                    // Calculate selectedMonthYear and collect totalBudgetEntry outside LazyColumn
                    val selectedMonthYear = String.format(Locale.US, "%04d-%02d", selectedYear, selectedMonth + 1)
                    val monthlyBudgets = allBudgets.filter {
                        it.monthYear == selectedMonthYear &&
                        it.category != com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
                    }
                    val totalBudgetEntry by budgetRepository.getTotalBudgetEntry(selectedMonthYear)
                        .collectAsState(initial = null)

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 100.dp)
                    ) {
                        // Month Navigation Header
                        item {
                            BudgetMonthHeader(
                                selectedMonth = selectedMonth,
                                selectedYear = selectedYear,
                                onPrevious = {
                                    if (selectedMonth == 0) {
                                        selectedMonth = 11
                                        selectedYear--
                                    } else selectedMonth--
                                },
                                onNext = {
                                    if (selectedMonth == 11) {
                                        selectedMonth = 0
                                        selectedYear++
                                    } else selectedMonth++
                                }
                            )
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }


                        // Budget Summary Card
                        item {
                            // Use dedicated Total Budget if set, otherwise sum of category budgets
                            val effectiveTotalBudget = totalBudgetEntry?.amount
                                ?: monthlyBudgets.sumOf { it.amount }
                            val totalSpent = processedCategoryTotals.sumOf { it.total }
                            val hasDedicatedTotalBudget = totalBudgetEntry != null

                            BudgetSummaryCard(
                                totalBudget = effectiveTotalBudget,
                                totalSpent = totalSpent,
                                hasDedicatedBudget = hasDedicatedTotalBudget,
                                onEditClick = {
                                    showBudgetScreenFor = com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
                                }
                            )
                        }

                    item { Spacer(modifier = Modifier.height(20.dp)) }

                    // Budgeted Categories Section
                    val validBudgets = monthlyBudgets.filter {
                        !it.category.equals("undefined", ignoreCase = true) &&
                        !it.category.equals("general", ignoreCase = true) &&
                        !it.category.equals("other_expense", ignoreCase = true) &&
                        !it.category.equals("other", ignoreCase = true)
                    }

                    if (validBudgets.isNotEmpty()) {
                        item {
                            Text(
                                text = "Budgeted Categories",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }

                        item { Spacer(modifier = Modifier.height(12.dp)) }

                        items(validBudgets.size) { index ->
                            val budget = validBudgets[index]
                            val spent = processedCategoryTotals.find {
                                it.category.equals(budget.category, ignoreCase = true)
                            }?.total ?: 0L
                            BudgetListItem(
                                categoryId = budget.category,
                                budgetAmount = budget.amount,
                                spentAmount = spent,
                                onClick = { showDetailCategoryScreen = budget.category }
                            )
                            if (index < validBudgets.size - 1) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    // Unbudgeted Categories Section
                    val budgetedCategoryIds = validBudgets.map { it.category.lowercase() }.toSet()
                    val unbudgetedCategories = processedCategoryTotals.filter {
                        it.category.lowercase() !in budgetedCategoryIds &&
                        !it.category.equals("undefined", ignoreCase = true) &&
                        !it.category.equals("general", ignoreCase = true) &&
                        !it.category.equals("other_expense", ignoreCase = true) &&
                        !it.category.equals("other", ignoreCase = true)
                    }

                    if (unbudgetedCategories.isNotEmpty()) {
                        item { Spacer(modifier = Modifier.height(24.dp)) }

                        item {
                            Text(
                                text = "Without Budget",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextSecondary
                            )
                        }

                        item { Spacer(modifier = Modifier.height(12.dp)) }

                        items(unbudgetedCategories.size) { index ->
                            val category = unbudgetedCategories[index]
                            UnbudgetedListItem(
                                categoryId = category.category,
                                spentAmount = category.total,
                                onSetBudget = { showBudgetScreenFor = category.category }
                            )
                            if (index < unbudgetedCategories.size - 1) {
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }

                // Persistent Add Budget Button
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.White)
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = { showBudgetScreenFor = "new_budget" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Add Budget",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
}

// ============== REPORT PERIOD SELECTOR (MoMo Style - Dialog Based) ==============
@Composable
fun ReportPeriodSelector(
    selectedPeriod: ReportPeriod,
    onPeriodChange: (ReportPeriod) -> Unit,
    currentDateText: String,
    currentMonth: Int,
    currentYear: Int,
    currentWeek: Int,
    currentDay: Int,
    onDateSelected: (day: Int, week: Int, month: Int, year: Int) -> Unit,
    @Suppress("UNUSED_PARAMETER")
    onPrevious: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER")
    onNext: () -> Unit = {},
    customStart: Long,
    customEnd: Long,
    onCustomRangeChange: (Long, Long) -> Unit,
    weekStart: Long,
    onWeekStartChange: (Long) -> Unit
) {
    val context = LocalContext.current
    var showPeriodDialog by remember { mutableStateOf(false) }

    // For visual pickers - initialize from current values
    var tempSelectedDay by remember { mutableStateOf(currentDay) }
    var tempSelectedMonth by remember { mutableStateOf(currentMonth) }
    var tempSelectedYear by remember { mutableStateOf(currentYear) }
    var tempSelectedWeek by remember { mutableStateOf(currentWeek) }

    // Sync temp values when dialog opens
    LaunchedEffect(showPeriodDialog) {
        if (showPeriodDialog) {
            tempSelectedDay = currentDay
            tempSelectedMonth = currentMonth
            tempSelectedYear = currentYear
            tempSelectedWeek = currentWeek
        }
    }

    // Main Date Display Card (Styled like BudgetMonthHeader)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Primary.copy(alpha = 0.15f),
                            Primary.copy(alpha = 0.05f)
                        )
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = 1.dp,
                    color = Primary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Primary.copy(alpha = 0.3f), CircleShape)
                        .clickable { onPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous",
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Center Date Display (Clickable for Dialog)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = null
                        ) { showPeriodDialog = true },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = Primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = currentDateText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${selectedPeriod.label} Report",
                        fontSize = 12.sp,
                        color = TextSecondary.copy(alpha = 0.8f)
                    )
                }

                // Next Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Primary.copy(alpha = 0.3f), CircleShape)
                        .clickable { onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next",
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }

    // Period + Date Selection Dialog with Visual Pickers
    if (showPeriodDialog) {
        AlertDialog(
            onDismissRequest = { showPeriodDialog = false },
            title = {
                Text(
                    "Select Report Period",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Period Type Tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(BackgroundGray100)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ReportPeriod.entries.forEach { period ->
                            val isSelected = period == selectedPeriod
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Primary else Color.Transparent)
                                    .clickable { onPeriodChange(period) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (period) {
                                        ReportPeriod.DAY -> "D"
                                        ReportPeriod.WEEK -> "W"
                                        ReportPeriod.MONTH -> "M"
                                        ReportPeriod.YEAR -> "Y"
                                        ReportPeriod.CUSTOM -> "C"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else TextSecondary
                                )
                            }
                        }
                    }

                    // Visual Picker based on Period Type
                    when (selectedPeriod) {
                        ReportPeriod.DAY -> {
                            // Day Picker - Use native DatePicker
                            Text("Tap the calendar icon above to change date", fontSize = 12.sp, color = TextSecondary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundGray100)
                                    .clickable {
                                        val datePicker = android.app.DatePickerDialog(
                                            context,
                                            { _, _, _, _ ->
                                                onPeriodChange(selectedPeriod) // trigger update
                                            },
                                            tempSelectedYear,
                                            tempSelectedMonth,
                                            Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                                        )
                                        datePicker.show()
                                    }
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Icon(Icons.Default.CalendarToday, "Pick Date", tint = Primary)
                                    // Spacer(Modifier.width(8.dp))
                                    Text(currentDateText, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        ReportPeriod.MONTH -> {
                            // Month Picker - 3x4 Grid
                            val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

                            // Year selector
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { tempSelectedYear-- }) {
                                    Text("◀", fontSize = 18.sp, color = Primary)
                                }
                                Text(
                                    "$tempSelectedYear",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                                IconButton(onClick = { tempSelectedYear++ }) {
                                    Text("▶", fontSize = 18.sp, color = Primary)
                                }
                            }

                            // Month Grid
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (row in 0..3) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        for (col in 0..2) {
                                            val monthIndex = row * 3 + col
                                            val isSelected = monthIndex == tempSelectedMonth
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSelected) Primary else BackgroundGray100)
                                                    .clickable { tempSelectedMonth = monthIndex }
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    monthNames[monthIndex],
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color.White else TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ReportPeriod.YEAR -> {
                            // Year Picker - Grid of years
                            val currentYear = Calendar.getInstance().get(Calendar.YEAR)
                            val years = (currentYear - 5..currentYear + 2).toList()

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (row in years.chunked(4)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        row.forEach { year ->
                                            val isSelected = year == tempSelectedYear
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (isSelected) Primary else BackgroundGray100)
                                                    .clickable { tempSelectedYear = year }
                                                    .padding(vertical = 12.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "$year",
                                                    fontSize = 14.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color.White else TextPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        ReportPeriod.WEEK -> {
                            // Week Picker - Calendar style with weeks

                            // Month/Year selector for week view
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    if (tempSelectedMonth == 0) {
                                        tempSelectedMonth = 11
                                        tempSelectedYear--
                                    } else tempSelectedMonth--
                                }) {
                                    Text("◀", fontSize = 18.sp, color = Primary)
                                }
                                val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                                        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
                                Text(
                                    "${monthNames[tempSelectedMonth]} $tempSelectedYear",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(onClick = {
                                    if (tempSelectedMonth == 11) {
                                        tempSelectedMonth = 0
                                        tempSelectedYear++
                                    } else tempSelectedMonth++
                                }) {
                                    Text("▶", fontSize = 18.sp, color = Primary)
                                }
                            }

                            // Standard Mon-Sun Calendar
                            val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

                            // Render Headers
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                weekDays.forEach { day ->
                                    Text(
                                        day,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextHint,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            // Render Grid Rows
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Determine 1st of Month
                                val firstOfMonth = Calendar.getInstance().apply {
                                    set(tempSelectedYear, tempSelectedMonth, 1, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }

                                // Determine Start of Grid (First Monday)
                                // If 1st is Mon, start there. If Wed, go back 2 days.
                                // Calendar.DAY_OF_WEEK: Sun=1, Mon=2...
                                val dow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
                                val daysBack = if (dow == Calendar.SUNDAY) 6 else dow - 2

                                val gridStartCal = (firstOfMonth.clone() as Calendar).apply {
                                    add(Calendar.DAY_OF_YEAR, -daysBack)
                                }

                                for (weekOffset in 0..5) {
                                    // Row represents a Mon-Sun week
                                    val rowStartCal = (gridStartCal.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, weekOffset * 7)
                                    }

                                    // Skip if we've drifted too far from the selected month
                                    if (weekOffset > 0 && rowStartCal.get(Calendar.MONTH) != tempSelectedMonth && rowStartCal.get(Calendar.MONTH) != (tempSelectedMonth + 11) % 12) {
                                        continue
                                    }

                                    // Determine week number from the "representative" day
                                    // But logic is now: Arbitrary Start.

                                    // Row (Mon-Sun still).
                                    // Click on Day -> Set weekStart.

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (dayOffset in 0..6) {
                                            val currentDayCal = (rowStartCal.clone() as Calendar).apply {
                                                add(Calendar.DAY_OF_YEAR, dayOffset)
                                                set(Calendar.HOUR_OF_DAY, 0)
                                                set(Calendar.MINUTE, 0)
                                                set(Calendar.SECOND, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }

                                            val dayMillis = currentDayCal.timeInMillis

                                            // Check if part of selected 7-day period
                                            // period = weekStart .. weekStart+6d
                                            // Normalize weekStart
                                            val wsCal = Calendar.getInstance().apply {
                                                timeInMillis = weekStart
                                                set(Calendar.HOUR_OF_DAY, 0)
                                                set(Calendar.MINUTE, 0)
                                                set(Calendar.SECOND, 0)
                                                set(Calendar.MILLISECOND, 0)
                                            }
                                            val wsMillis = wsCal.timeInMillis
                                            val diff = (dayMillis - wsMillis) / (24*3600*1000)
                                            val isSelected = diff in 0..6

                                            val isCurrentMonth = currentDayCal.get(Calendar.MONTH) == tempSelectedMonth
                                            val displayDay = currentDayCal.get(Calendar.DAY_OF_MONTH).toString()

                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .aspectRatio(1f)
                                                    .clip(CircleShape)
                                                    .background(if (isSelected) Primary.copy(alpha = 0.2f) else Color.Transparent)
                                                    .clickable {
                                                        // Set this day as start of week
                                                        onWeekStartChange(dayMillis)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    displayDay,
                                                    fontSize = 11.sp,
                                                    color = if (isSelected) Primary else if (isCurrentMonth) TextPrimary else TextSecondary.copy(alpha = 0.5f),
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Show selected week date range (Using weekStart)
                            Spacer(Modifier.height(12.dp))
                            val wsCal = Calendar.getInstance().apply { timeInMillis = weekStart }
                            val wsText = SimpleDateFormat("dd MMM", Locale.ENGLISH).format(wsCal.time)
                            wsCal.add(Calendar.DAY_OF_YEAR, 6)
                            val weText = SimpleDateFormat("dd MMM", Locale.ENGLISH).format(wsCal.time)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Primary.copy(alpha = 0.1f))
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "📅 Week: $wsText → $weText",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary
                                )
                            }
                        }

                        ReportPeriod.CUSTOM -> {
                            // Custom Range - Combined Date Range Display
                            // Use passed params: customStart, customEnd
                            val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH) }

                            Text("📅 Custom Date Range", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

                            Spacer(Modifier.height(12.dp))

                            // Combined Date Range Card
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundGray100)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Start Date Box
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Primary.copy(alpha = 0.1f))
                                        .clickable {
                                            val cal = Calendar.getInstance().apply { timeInMillis = customStart }
                                            android.app.DatePickerDialog(
                                                context,
                                                { _, year, month, day ->
                                                    val newStart = Calendar.getInstance().apply {
                                                        set(year, month, day, 0, 0, 0)
                                                        set(Calendar.MILLISECOND, 0)
                                                    }.timeInMillis
                                                    onCustomRangeChange(newStart, customEnd)
                                                },
                                                cal.get(Calendar.YEAR),
                                                cal.get(Calendar.MONTH),
                                                cal.get(Calendar.DAY_OF_MONTH)
                                            ).show()
                                        }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("From", fontSize = 10.sp, color = TextSecondary)
                                    Text(
                                        dateFormat.format(customStart),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }

                                // Arrow
                                Text(
                                    "→",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Primary,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                // End Date Box
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Primary.copy(alpha = 0.1f))
                                        .clickable {
                                            val cal = Calendar.getInstance().apply { timeInMillis = customEnd }
                                            android.app.DatePickerDialog(
                                                context,
                                                { _, year, month, day ->
                                                    val newEnd = Calendar.getInstance().apply {
                                                        set(year, month, day, 23, 59, 59)
                                                        set(Calendar.MILLISECOND, 999)
                                                    }.timeInMillis
                                                    onCustomRangeChange(customStart, newEnd)
                                                },
                                                cal.get(Calendar.YEAR),
                                                cal.get(Calendar.MONTH),
                                                cal.get(Calendar.DAY_OF_MONTH)
                                            ).show()
                                        }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("To", fontSize = 10.sp, color = TextSecondary)
                                    Text(
                                        dateFormat.format(customEnd),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Primary
                                    )
                                }
                            }

                            // Duration preview
                            val daysDiff = ((customEnd - customStart) / (1000 * 60 * 60 * 24)).toInt()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    "📊 $daysDiff days selected",
                                    fontSize = 13.sp,
                                    color = Primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        // Apply selected values through callback
                        onDateSelected(
                            tempSelectedDay,
                            tempSelectedWeek,
                            tempSelectedMonth,
                            tempSelectedYear
                        )
                        showPeriodDialog = false
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Primary)
                        .padding(horizontal = 12.dp)
                ) {
                    Text("Apply", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPeriodDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            },
            containerColor = BackgroundCard,
            shape = RoundedCornerShape(20.dp)
        )
    }
}

// ============== SMART INSIGHT BANNER ==============
@Composable
fun SmartInsightBanner(
    insightText: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                brush = Brush.horizontalGradient(
                    colors = listOf(GradientSmartInsightStart, GradientSmartInsightEnd)
                )
            )
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            // Sparkle Icon
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(PrimaryLight.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Text("✨", fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Text Content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Smart Insight",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = insightText,
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
            }

            // Close Button
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss",
                tint = TextHint,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onDismiss() }
            )
        }
    }
}

// ============== DONUT CHART CARD ==============
@Composable
fun DonutChartCard(
    totalAmount: Long,
    categoryTotals: List<CategoryTotal>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    // Use all categories for the chart (percentage is calculated from total)
    val totalDisplayed = categoryTotals.sumOf { it.total }

    // Calculate angles - move currentAngle inside remember block
    val chartDataList = remember(categoryTotals, totalDisplayed) {
        var currentAngle = -90f
        categoryTotals.map { item ->
            val sweep = if (totalDisplayed > 0) (item.total.toFloat() / totalDisplayed) * 360f else 0f
            val start = currentAngle
            currentAngle += sweep

            // Resolve Color
            val cat = com.chulo.kaching.adapters.CategoryGridAdapter.DEFAULT_CATEGORIES.find {
                it.name.equals(item.category, ignoreCase = true)
            }
            val colorInt = try {
                 if (cat != null) cat.colorHex.toColorInt()
                 else android.graphics.Color.GRAY
            } catch (_: Exception) { android.graphics.Color.GRAY }

            val catInfo = getCategoryById(item.category)

            // Determine if label should be on left side
            var midAngle = start + sweep / 2
            while (midAngle < 0) midAngle += 360
            while (midAngle >= 360) midAngle -= 360
            val isLeft = midAngle > 90 && midAngle < 270

            ChartSliceData(
                category = item,
                startAngle = start,
                sweepAngle = sweep,
                color = Color(colorInt),
                icon = catInfo.iconResId,
                emoji = catInfo.emoji,
                percentage = if (totalDisplayed > 0) kotlin.math.round(item.total.toFloat() / totalDisplayed * 100).toInt() else 0,
                isLeftSide = isLeft
            )
        }
    }

    // Fixed large donut chart size - the donut itself is 85dp radius with ~47dp stroke
    val fixedDonutSize = 220.dp

    // Calculate required height for labels - each label needs space for icon row + name text
    val categoryCount = categoryTotals.size
    val leftSideCount = chartDataList.count { it.isLeftSide }
    val rightSideCount = categoryCount - leftSideCount
    val maxItemsPerSide = maxOf(leftSideCount, rightSideCount)

    // Each label item is approximately 56dp (icon row ~26dp + name text ~18dp + padding/spacing)
    // Increased to ensure labels are not cut off
    val labelItemHeight = 56.dp
    val labelSpacing = 6.dp
    val requiredLabelHeight = (maxItemsPerSide * labelItemHeight.value + (maxItemsPerSide - 1).coerceAtLeast(0) * labelSpacing.value).dp

    // Chart height is the maximum of fixed donut size and required label space, with extra padding
    val chartHeight = maxOf(fixedDonutSize, requiredLabelHeight + 80.dp)

    // 2. Render Layout
    val gradientBrush = Brush.horizontalGradient(
        colors = listOf(GradientStart, GradientEnd)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Gradient Header for Total Spending
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(gradientBrush)
                    .padding(vertical = 20.dp, horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Total Spending",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextCard.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = formatCurrency(totalAmount),
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextCard
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 0.dp)
                .height(chartHeight)
        ) {
            DonutChartCustomLayout(
                slices = chartDataList,
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected
            )
        }
    }
}

data class ChartSliceData(
    val category: CategoryTotal,
    val startAngle: Float,
    val sweepAngle: Float,
    val color: Color,
    val icon: Int?,
    val emoji: String,
    val percentage: Int,
    val isLeftSide: Boolean = false
)

@Composable
fun DonutChartCustomLayout(
    slices: List<ChartSliceData>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    fixedDonutRadiusDp: Float = 80f
) {
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fixedRadiusPx = with(density) { fixedDonutRadiusDp.dp.toPx() }
    Layout(
        content = {
            slices.forEach { slice ->
                ChartLabelItem(
                    slice = slice,
                    onClick = { onCategorySelected(if (slice.category.category == selectedCategory) null else slice.category.category) }
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(slices, selectedCategory, fixedRadiusPx) {
                detectTapGestures { tapOffset: Offset ->
                    val width = this.size.width.toFloat()
                    val height = this.size.height.toFloat()
                    val center = Offset(width / 2f, height / 2f)
                    // Use fixed radius for the donut
                    val radiusPx = fixedRadiusPx
                    val donutThickness = radiusPx * 0.55f

                    // Calculate distance from center
                    val dx = tapOffset.x - center.x
                    val dy = tapOffset.y - center.y
                    val distance = sqrt((dx * dx + dy * dy).toDouble()).toFloat()

                    // Check if tap is within donut ring
                    val innerRadius = radiusPx - donutThickness / 2f
                    val outerRadius = radiusPx + donutThickness / 2f + with(density) { 6.dp.toPx() } // Include highlight area

                    if (distance >= innerRadius && distance <= outerRadius) {
                        // Calculate angle of tap (in degrees, 0 = right, going clockwise)
                        var angle = atan2(dy, dx) * (180f / PI.toFloat())
                        // Normalize to 0-360
                        if (angle < 0) angle += 360f

                        // Find which slice was tapped
                        for (slice in slices) {
                            var startAngle = slice.startAngle
                            var endAngle = startAngle + slice.sweepAngle

                            // Normalize angles to 0-360
                            while (startAngle < 0) startAngle += 360f
                            while (endAngle < 0) endAngle += 360f

                            // Check if angle is within this slice
                            val isInSlice = if (startAngle <= endAngle) {
                                angle >= startAngle && angle <= endAngle
                            } else {
                                // Slice wraps around 360
                                angle >= startAngle || angle <= endAngle
                            }

                            if (isInSlice) {
                                val newSelection = if (slice.category.category == selectedCategory) null else slice.category.category
                                onCategorySelected(newSelection)
                                break
                            }
                        }
                    }
                }
            }
            .drawBehind {
                val width = this.size.width
                val height = this.size.height
                val center = Offset(width / 2f, height / 2f)
                // Use fixed radius for the donut
                val radiusPx = fixedRadiusPx
                val donutThickness = radiusPx * 0.55f // Thicker stroke = smaller inner circle

                // --- DRAW DONUT ---
                slices.forEach { slice ->
                    val isSelected = slice.category.category == selectedCategory
                    // Slightly larger highlight when selected
                    val stroke = if (isSelected) donutThickness + 6.dp.toPx() else donutThickness

                    drawArc(
                        color = slice.color,
                        startAngle = slice.startAngle,
                        sweepAngle = slice.sweepAngle,
                        useCenter = false,
                        topLeft = Offset(center.x - radiusPx, center.y - radiusPx),
                        size = androidx.compose.ui.geometry.Size(radiusPx * 2, radiusPx * 2),
                        style = Stroke(width = stroke, cap = StrokeCap.Butt)
                    )

                    // Draw white divider
                    val endAngleRad = (slice.startAngle + slice.sweepAngle) * (PI / 180).toFloat()
                    val lineStart = Offset(
                        center.x + (radiusPx - stroke / 2) * cos(endAngleRad),
                        center.y + (radiusPx - stroke / 2) * sin(endAngleRad)
                    )
                    val lineEnd = Offset(
                        center.x + (radiusPx + stroke / 2) * cos(endAngleRad),
                        center.y + (radiusPx + stroke / 2) * sin(endAngleRad)
                    )

                    drawLine(
                        color = Color.White,
                        start = lineStart,
                        end = lineEnd,
                        strokeWidth = with(this@drawBehind) { 2.dp.toPx() }
                    )
                }
            }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight

        // Use fixed donut radius for positioning labels
        val donutRadius = fixedRadiusPx

        val placeables = measurables.map { it.measure(constraints.copy(minWidth = 0, minHeight = 0)) }

        layout(width, height) {
            val leftItems = mutableListOf<Pair<Int, ChartSliceData>>()
            val rightItems = mutableListOf<Pair<Int, ChartSliceData>>()

            slices.forEachIndexed { index, slice ->
                var mid = slice.startAngle + slice.sweepAngle / 2
                while (mid < 0) mid += 360
                while (mid >= 360) mid -= 360
                if (mid > 90 && mid < 270) leftItems.add(index to slice) else rightItems.add(index to slice)
            }

             fun getProjectedY(slice: ChartSliceData): Float {
                 val mid = slice.startAngle + slice.sweepAngle / 2
                 val rad = mid * (Math.PI / 180).toFloat()
                 return height / 2f + sin(rad) * donutRadius
             }
             leftItems.sortBy { getProjectedY(it.second) }
             rightItems.sortBy { getProjectedY(it.second) }

             // Dynamic sizing based on number of items
             val maxItemsPerSide = maxOf(leftItems.size, rightItems.size)
             val spacingDp = when {
                 maxItemsPerSide <= 2 -> 8.dp
                 maxItemsPerSide <= 3 -> 5.dp
                 maxItemsPerSide <= 4 -> 3.dp
                 else -> 2.dp
             }
             val verticalSpacing = with(density) { spacingDp.toPx() }

              // Layout Left - position labels at left edge of screen, left-aligned
              val leftMeasuredHeights = leftItems.map { placeables[it.first].height }
              val totalLeftHeight = leftMeasuredHeights.sum() + (leftItems.size - 1).coerceAtLeast(0) * verticalSpacing
              var yCursorLeft = (height - totalLeftHeight) / 2f
              if (yCursorLeft < 0f) yCursorLeft = 0f

              leftItems.forEach { (index, _) ->
                  val p = placeables[index]
                  // Position left labels at left edge of screen
                  p.place(0, yCursorLeft.toInt())
                  yCursorLeft += p.height + verticalSpacing
              }

              // Layout Right - position labels at right edge of screen, right-aligned
              val rightMeasuredHeights = rightItems.map { placeables[it.first].height }
              val totalRightHeight = rightMeasuredHeights.sum() + (rightItems.size - 1).coerceAtLeast(0) * verticalSpacing
              var yCursorRight = (height - totalRightHeight) / 2f
              if (yCursorRight < 0f) yCursorRight = 0f

             rightItems.forEach { (index, _) ->
                 val p = placeables[index]
                 // Position right labels at right edge of screen
                 p.place(width - p.width, yCursorRight.toInt())
                 yCursorRight += p.height + verticalSpacing
             }
         }
    }
}

@Composable
fun ChartLabelItem(
    slice: ChartSliceData,
    onClick: () -> Unit
) {
    // Left-side labels are left-aligned, right-side labels are right-aligned
    val horizontalAlignment = if (slice.isLeftSide) Alignment.Start else Alignment.End
    val textAlign = if (slice.isLeftSide) TextAlign.Start else TextAlign.End

    // Increased fixed sizing - designed to fit long category names without overlapping donut
    val iconSize = 14.dp
    val fontSize = 11.sp
    val nameFontSize = 10.sp
    val horizontalPadding = 6.dp

    Column(
        horizontalAlignment = horizontalAlignment,
        modifier = Modifier
            .widthIn(max = 100.dp)
            .clickable { onClick() }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(slice.color.copy(alpha = 0.12f))
                .padding(horizontal = horizontalPadding, vertical = 3.dp)
        ) {
             if (slice.icon != null) {
                Icon(
                    painter = painterResource(id = slice.icon),
                    contentDescription = null,
                    tint = slice.color,
                    modifier = Modifier.size(iconSize)
                )
             } else {
                 Text(slice.emoji, fontSize = fontSize)
             }
             Spacer(modifier = Modifier.width(3.dp))
             Text(
                 "${slice.percentage}%",
                 fontSize = fontSize,
                 fontWeight = FontWeight.Bold,
                 color = slice.color
             )
        }

        Text(
            text = getCategoryById(slice.category.category).name,
            fontSize = nameFontSize,
            fontWeight = FontWeight.Medium,
            color = TextSecondary,
            textAlign = textAlign,
            modifier = Modifier.padding(horizontal = 2.dp),
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}
@Composable
fun CategoryBreakdownItem(
    category: CategoryTotal,
    isSelected: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    // Use shared helper
    val catInfo = getCategoryById(category.category)
    val categoryColor = catInfo.color
    val categoryName = catInfo.name
    val iconResId = catInfo.iconResId

    // Check if this is the undefined category
    val isUndefinedCategory = category.category.equals("undefined", ignoreCase = true) ||
                               category.category.equals("general", ignoreCase = true)

    // Highlight Logic: Border if selected, transparent otherwise
    val borderStroke = if (isSelected) BorderStroke(1.5.dp, Primary) else null
    val shape = RoundedCornerShape(12.dp)

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (!isUndefinedCategory) Modifier.clickable { onClick() } else Modifier)
                .then(if (isSelected) Modifier.border(borderStroke!!, shape) else Modifier)
                .padding(vertical = 10.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Emoji/Icon + Category Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Icon Box - slightly larger
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(categoryColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconResId),
                        contentDescription = null,
                        tint = categoryColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = categoryName,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (isSelected) Primary else TextPrimary,
                    fontSize = 16.sp
                )
            }

            // Right: Amount + Arrow (no arrow for Undefined category)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatCurrency(category.total),
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    fontSize = 16.sp
                )

                // Fixed size Box for arrow ensure amounts stay aligned even if arrow is gone
                Box(
                    modifier = Modifier.width(24.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (!isUndefinedCategory) {
                        Text(
                            text = ">",
                            fontSize = 16.sp,
                            color = TextSecondary,
                            fontWeight = FontWeight.Light
                        )
                    }
                }
            }
        }

        // Horizontal Line Separator - directly attached, no margin
        if (showDivider) {
            HorizontalDivider(
                color = Color(0xFFE8E8E8),
                thickness = 1.dp
            )
        }
    }
}

// ============== EMPTY STATE ==============
@Composable
fun EmptyBreakdownState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("📊", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "No spending data this month",
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextHint
        )
    }
}

// ============== BUDGET OVERVIEW CARD ==============
@Composable
fun BudgetOverviewCard(
    categoryTotals: List<CategoryTotal>,
    budgets: List<com.chulo.kaching.data.Budget>,
    onCategoryClick: (String) -> Unit,
    onSetBudget: (String) -> Unit = onCategoryClick // Default to same behavior
) {
    // Filter out undefined category from budgets (case-insensitive)
    val validBudgets = budgets.filter {
        !it.category.equals("undefined", ignoreCase = true) &&
        !it.category.equals("general", ignoreCase = true)
    }
    val budgetedCategoryIds = validBudgets.map { it.category }.toSet()

    // Categories with spending but no budget (excluding undefined, case-insensitive)
    val unbudgetedCategories = categoryTotals.filter {
        it.category !in budgetedCategoryIds &&
        !it.category.equals("undefined", ignoreCase = true) &&
        !it.category.equals("general", ignoreCase = true)
    }

    // Create budgeted items from actual database budgets (excluding undefined)
    val budgetedItems = validBudgets.map { budget ->
        Triple(
            budget.category,
            budget.amount,
            categoryTotals.find { it.category == budget.category }?.total ?: 0L
        )
    }

    if (budgetedItems.isEmpty() && unbudgetedCategories.isEmpty()) {
        return
    }

    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val totalItems = budgetedItems.size + unbudgetedCategories.size

    Column {
        // Space above section
        Spacer(modifier = Modifier.height(24.dp))

        // Header with title and arrow button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Spending Budget",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )

            if (totalItems > 1) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFE5F1))
                        .clickable {
                            scope.launch {
                                val currentIndex = lazyListState.firstVisibleItemIndex
                                val nextIndex = if (currentIndex < totalItems - 1) currentIndex + 1 else 0
                                lazyListState.animateScrollToItem(nextIndex)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next Budget",
                        tint = Color(0xFFE91E63),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        LazyRow(
            state = lazyListState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // First show budgeted items
            items(budgetedItems) { (categoryId, budget, spent) ->
                BudgetItemCard(
                    categoryId = categoryId,
                    budget = budget,
                    spent = spent,
                    onClick = { onCategoryClick(categoryId) }
                )
            }

            // Then show unbudgeted items with "Create Budget" design
            items(unbudgetedCategories) { categoryTotal ->
                CreateBudgetItemCard(
                    categoryId = categoryTotal.category,
                    spent = categoryTotal.total,
                    onClick = { onCategoryClick(categoryTotal.category) },
                    onSetBudget = { onSetBudget(categoryTotal.category) }
                )
            }
        }
    }
}

@Composable
fun CreateBudgetItemCard(
    categoryId: String,
    spent: Long,
    onClick: () -> Unit,
    onSetBudget: () -> Unit = onClick // Default to same behavior
) {
    val catInfo = getCategoryById(categoryId)
    val categoryColor = catInfo.color

    Card(
        modifier = Modifier
            .width(160.dp)
            .height(220.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Top
            ) {
                // Category Name
                Text(
                    text = catInfo.name,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Empty/Placeholder Progress Ring
                Box(
                    modifier = Modifier.size(85.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.Canvas(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        drawArc(
                            color = Color(0xFFF5F5F5),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                width = 12.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        )
                    }

                    // Category Icon (Gray/Muted)
                    Icon(
                        painter = painterResource(id = catInfo.iconResId),
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier.size(35.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Spending Info
                Text(
                    text = "No budget set",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )
            }

            // "Set now ->" Footer
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFFE5F1)) // Light pink background
                    .clickable { onSetBudget() }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "Set now",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFE91E63) // Pink color
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = Color(0xFFE91E63),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetItemCard(
    categoryId: String,
    budget: Long,
    spent: Long,
    onClick: () -> Unit
) {
    val catInfo = getCategoryById(categoryId)
    val progress = (spent.toFloat() / budget).coerceIn(0f, 1f)
    val remaining = (budget - spent).coerceAtLeast(0L)
    val isOverBudget = spent > budget
    val categoryColor = catInfo.color

    Card(
        modifier = Modifier
            .width(160.dp)
            .height(220.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            // Category Name
            Text(
                text = catInfo.name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Progress Ring with Icon
            Box(
                modifier = Modifier.size(85.dp),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.foundation.Canvas(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Gray background circle
                    drawArc(
                        color = Color(0xFFF5F5F5),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 12.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                    // Progress arc
                    drawArc(
                        color = if (isOverBudget) Expense else categoryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = 12.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    )
                }

                // Category Icon
                Icon(
                    painter = painterResource(id = catInfo.iconResId),
                    contentDescription = null,
                    tint = if (isOverBudget) Expense else categoryColor,
                    modifier = Modifier.size(35.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Remaining/Over Budget Info
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (isOverBudget) "Over Budget" else "Remaining",
                    fontSize = 16.sp,
                    color = if (isOverBudget) Expense else TextSecondary
                )
                Text(
                    text = if (isOverBudget) formatCurrency(spent - budget) else formatCurrency(remaining),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isOverBudget) Expense else categoryColor
                )
            }
        }
    }
}

// ============== BUDGET TAB COMPONENTS ==============

@Composable
fun BudgetMonthHeader(
    selectedMonth: Int,
    selectedYear: Int,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val months = listOf("January", "February", "March", "April", "May", "June",
                        "July", "August", "September", "October", "November", "December")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Primary.copy(alpha = 0.15f),
                            Primary.copy(alpha = 0.05f)
                        )
                    ),
                    shape = RoundedCornerShape(20.dp)
                )
                .border(
                    width = 1.dp,
                    color = Primary.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(20.dp)
                )
                .padding(horizontal = 8.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Primary.copy(alpha = 0.3f), CircleShape)
                        .clickable { onPrevious() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronLeft,
                        contentDescription = "Previous Month",
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // Month Display
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = Primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${months[selectedMonth]} $selectedYear",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary
                    )
                }

                // Next Button
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(1.dp, Primary.copy(alpha = 0.3f), CircleShape)
                        .clickable { onNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Next Month",
                        tint = Primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BudgetSummaryCard(
    totalBudget: Long,
    totalSpent: Long,
    hasDedicatedBudget: Boolean = false,
    onEditClick: () -> Unit = {}
) {
    val progress = if (totalBudget > 0) (totalSpent.toFloat() / totalBudget).coerceIn(0f, 1f) else 0f
    val remaining = totalBudget - totalSpent
    val isOverBudget = totalSpent > totalBudget

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEditClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverBudget) Color(0xFFFFF3F3) else Color(0xFFF0FFF4)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Total Budget",
                            fontSize = 14.sp,
                            color = TextSecondary
                        )
                        if (hasDedicatedBudget) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "✓",
                                fontSize = 12.sp,
                                color = Primary
                            )
                        }
                    }
                    Text(
                        text = formatCurrency(totalBudget),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    if (!hasDedicatedBudget && totalBudget > 0) {
                        Text(
                            text = "(sum of categories)",
                            fontSize = 11.sp,
                            color = TextSecondary.copy(alpha = 0.7f)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = if (isOverBudget) "Over Budget" else "Remaining",
                        fontSize = 14.sp,
                        color = if (isOverBudget) Expense else Income
                    )
                    Text(
                        text = formatCurrency(kotlin.math.abs(remaining)),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOverBudget) Expense else Income
                    )
                    Text(
                        text = "Tap to edit",
                        fontSize = 11.sp,
                        color = Primary.copy(alpha = 0.7f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFE0E0E0))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isOverBudget) Expense else Primary)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Spent ${formatCurrency(totalSpent)} of ${formatCurrency(totalBudget)} (${(progress * 100).toInt()}%)",
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
fun BudgetListItem(
    categoryId: String,
    budgetAmount: Long,
    spentAmount: Long,
    onClick: () -> Unit
) {
    val category = getCategoryById(categoryId)
    val progress = if (budgetAmount > 0) (spentAmount.toFloat() / budgetAmount).coerceIn(0f, 1f) else 0f
    val isOverBudget = spentAmount > budgetAmount
    val categoryColor = category.color

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = category.iconResId),
                    contentDescription = category.name,
                    tint = categoryColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = category.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${formatCurrency(spentAmount)} / ${formatCurrency(budgetAmount)}",
                        fontSize = 13.sp,
                        color = if (isOverBudget) Expense else TextSecondary
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Progress Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFE8E8E8))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (isOverBudget) Expense else categoryColor)
                    )
                }
            }
        }
    }
}

@Composable
fun UnbudgetedListItem(
    categoryId: String,
    spentAmount: Long,
    onSetBudget: () -> Unit
) {
    val category = getCategoryById(categoryId)
    val categoryColor = category.color

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSetBudget() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE0E0E0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = category.iconResId),
                    contentDescription = category.name,
                    tint = categoryColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Text(
                    text = "Spent ${formatCurrency(spentAmount)}",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }

            // Set Budget Button
            TextButton(
                onClick = onSetBudget,
                colors = ButtonDefaults.textButtonColors(contentColor = Primary)
            ) {
                Text(
                    text = "Set Budget",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

// ============== CATEGORY PICKER FOR BUDGET ==============

@Composable
fun NewBudgetDialog(
    monthName: String,
    budgetedCategoryIds: Set<String> = emptySet(), // Categories that already have budgets
    hasTotalBudget: Boolean = false, // Whether total budget is already set
    onDismiss: () -> Unit,
    onCategorySelected: (categoryId: String) -> Unit
) {
    // Get all expense categories (excluding income and system categories)
    val expenseCategories = remember {
        allCategories.values.filter {
            // Exclude income categories
            it.id != "salary" && it.id != "bonus" && it.id != "investment_return" &&
            it.id != "other_income" && it.id != "profit" && it.id != "debt_collect" &&
            it.id != "subsidy" && it.id != "investment_income" && it.id != "business" &&
            // Exclude system categories
            it.id != "undefined" && it.id != "general" &&
            it.id != "balance_adjustment" && it.id != "other_expense" && it.id != "other" &&
            it.id != "action_more"
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Select Category",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "for $monthName",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Total Budget Option at top
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onCategorySelected(com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY)
                            onDismiss()
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (hasTotalBudget) Income.copy(alpha = 0.1f) else Primary.copy(alpha = 0.1f)
                    ),
                    border = BorderStroke(1.dp, if (hasTotalBudget) Income.copy(alpha = 0.3f) else Primary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (hasTotalBudget) Income.copy(alpha = 0.2f) else Primary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "∑",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasTotalBudget) Income else Primary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Total Budget",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                            Text(
                                text = if (hasTotalBudget) "Edit total budget" else "Set budget for all expenses",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                        }
                        if (hasTotalBudget) {
                            Text(
                                text = "Edit",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Income
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Or select a category:",
                    fontSize = 13.sp,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Category Grid
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(expenseCategories.size) { index ->
                        val category = expenseCategories[index]
                        val hasBudget = category.id in budgetedCategoryIds

                        Box {
                            CategoryItemView(
                                category = CategoryItem(
                                    id = category.id,
                                    name = category.name,
                                    iconResId = category.iconResId,
                                    iconEmoji = category.emoji,
                                    color = if (hasBudget) Income else category.color
                                ),
                                isSelected = hasBudget,
                                themeColor = if (hasBudget) Income else Expense,
                                onClick = {
                                    onCategorySelected(category.id)
                                    onDismiss()
                                }
                            )
                            // Show checkmark for budgeted categories
                            if (hasBudget) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 4.dp, y = (-4).dp)
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Income),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✓",
                                        fontSize = 10.sp,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp)
    )
}

// ============== HELPER FUNCTIONS ==============

fun formatCurrency(amount: Long): String {
    val formatter = DecimalFormat("#,###")
    return "${formatter.format(amount)}đ"
}

