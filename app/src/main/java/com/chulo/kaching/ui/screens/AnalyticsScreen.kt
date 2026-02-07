package com.chulo.kaching.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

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

    // Date/Period state
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.MONTH) }
    val calendar = remember { Calendar.getInstance() }
    var selectedDay by remember { mutableStateOf(calendar.get(Calendar.DAY_OF_MONTH)) }
    var selectedWeek by remember { mutableStateOf(calendar.get(Calendar.WEEK_OF_YEAR)) }
    var selectedMonth by remember { mutableStateOf(calendar.get(Calendar.MONTH)) }
    var selectedYear by remember { mutableStateOf(calendar.get(Calendar.YEAR)) }

    var weekStartMillis by remember {
        mutableStateOf(Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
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
    val pagerState = rememberPagerState(pageCount = { 2 })

    // Compute current date range for DetailCategoryScreen
    val currentDateRange = remember(selectedPeriod, selectedDay, selectedMonth, selectedYear, weekStartMillis, customStartMillis, customEndMillis) {
        when (selectedPeriod) {
            ReportPeriod.DAY -> {
                val cal = Calendar.getInstance().apply { set(selectedYear, selectedMonth, selectedDay, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
                val s = cal.timeInMillis
                cal.set(Calendar.HOUR_OF_DAY, 23); cal.set(Calendar.MINUTE, 59); cal.set(Calendar.SECOND, 59); cal.set(Calendar.MILLISECOND, 999)
                s to cal.timeInMillis
            }
            ReportPeriod.WEEK -> {
                val s = weekStartMillis
                val cal = Calendar.getInstance().apply { timeInMillis = s; add(Calendar.DAY_OF_YEAR, 6); set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59); set(Calendar.MILLISECOND, 999) }
                s to cal.timeInMillis
            }
            ReportPeriod.MONTH -> {
                val cal = Calendar.getInstance().apply { set(selectedYear, selectedMonth, 1, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
                val s = cal.timeInMillis
                cal.add(Calendar.MONTH, 1); cal.add(Calendar.MILLISECOND, -1)
                s to cal.timeInMillis
            }
            ReportPeriod.YEAR -> {
                val cal = Calendar.getInstance().apply { set(selectedYear, Calendar.JANUARY, 1, 0, 0, 0); set(Calendar.MILLISECOND, 0) }
                val s = cal.timeInMillis
                cal.set(selectedYear, Calendar.DECEMBER, 31, 23, 59, 59)
                s to cal.timeInMillis
            }
            ReportPeriod.CUSTOM -> customStartMillis to customEndMillis
        }
    }

    if (showDetailCategoryScreen != null) {
        DetailCategoryScreen(
            categoryId = showDetailCategoryScreen!!,
            repository = repository,
            startDate = currentDateRange.first,
            endDate = currentDateRange.second,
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

    // Process category totals (merge general/undefined)
    val processedCategoryTotals = remember(categoryTotals) {
        val undefinedList = categoryTotals.filter { it.category == "undefined" || it.category == "general" }
        val rest = categoryTotals.filter { it.category != "undefined" && it.category != "general" }
        val mergedUndefined = if (undefinedList.isNotEmpty()) {
            CategoryTotal("undefined", undefinedList.sumOf { it.total }, undefinedList.sumOf { it.count })
        } else null
        val result = rest.toMutableList()
        if (mergedUndefined != null) result.add(mergedUndefined)
        result.sortedByDescending { it.total }
    }

    val displayedSpending = processedCategoryTotals.sumOf { it.total }
    val monthsShort = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

    val currentDateText = when (selectedPeriod) {
        ReportPeriod.DAY -> {
            val cal = Calendar.getInstance().apply { set(selectedYear, selectedMonth, selectedDay) }
            SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(cal.time)
        }
        ReportPeriod.WEEK -> {
            val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
            val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH)
            val start = sdf.format(cal.time); cal.add(Calendar.DAY_OF_YEAR, 6)
            "$start - ${sdf.format(cal.time)}"
        }
        ReportPeriod.MONTH -> "${monthsShort[selectedMonth]} $selectedYear"
        ReportPeriod.YEAR -> "$selectedYear"
        ReportPeriod.CUSTOM -> {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
            "${sdf.format(customStartMillis)} - ${sdf.format(customEndMillis)}"
        }
    }

    val scope = rememberCoroutineScope()
    val tabs = listOf("Report", "Budgets")

    Column(modifier = Modifier.fillMaxSize().background(BackgroundPrimary)) {
        Text(
            text = "Analytics",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 16.dp)
        )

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
                    text = { Text(text = title, fontWeight = if (pagerState.currentPage == index) FontWeight.Bold else FontWeight.Normal) },
                    selectedContentColor = Primary,
                    unselectedContentColor = TextSecondary
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> ReportTabContent(
                    categoryTotals = processedCategoryTotals,
                    allBudgets = allBudgets,
                    selectedPeriod = selectedPeriod,
                    onPeriodChange = { selectedPeriod = it },
                    currentDateText = currentDateText,
                    currentMonth = selectedMonth,
                    currentYear = selectedYear,
                    currentWeek = selectedWeek,
                    currentDay = selectedDay,
                    onDateSelected = { d, w, m, y -> selectedDay = d; selectedWeek = w; selectedMonth = m; selectedYear = y },
                    onPrevious = {
                        when (selectedPeriod) {
                            ReportPeriod.DAY -> {
                                val cal = Calendar.getInstance().apply { set(selectedYear, selectedMonth, selectedDay); add(Calendar.DAY_OF_MONTH, -1) }
                                selectedDay = cal.get(Calendar.DAY_OF_MONTH); selectedMonth = cal.get(Calendar.MONTH); selectedYear = cal.get(Calendar.YEAR)
                            }
                            ReportPeriod.WEEK -> { weekStartMillis -= 7 * 24 * 3600 * 1000L }
                            ReportPeriod.MONTH -> { if (selectedMonth == 0) { selectedMonth = 11; selectedYear-- } else selectedMonth-- }
                            ReportPeriod.YEAR -> selectedYear--
                            else -> {}
                        }
                    },
                    onNext = {
                        when (selectedPeriod) {
                            ReportPeriod.DAY -> {
                                val cal = Calendar.getInstance().apply { set(selectedYear, selectedMonth, selectedDay); add(Calendar.DAY_OF_MONTH, 1) }
                                selectedDay = cal.get(Calendar.DAY_OF_MONTH); selectedMonth = cal.get(Calendar.MONTH); selectedYear = cal.get(Calendar.YEAR)
                            }
                            ReportPeriod.WEEK -> { weekStartMillis += 7 * 24 * 3600 * 1000L }
                            ReportPeriod.MONTH -> { if (selectedMonth == 11) { selectedMonth = 0; selectedYear++ } else selectedMonth++ }
                            ReportPeriod.YEAR -> selectedYear++
                            else -> {}
                        }
                    },
                    customStart = customStartMillis,
                    customEnd = customEndMillis,
                    onCustomRangeChange = { s, e -> customStartMillis = s; customEndMillis = e },
                    weekStart = weekStartMillis,
                    onWeekStartChange = { weekStartMillis = it },
                    totalSpending = displayedSpending,
                    selectedCategory = selectedCategory,
                    onCategorySelected = { selectedCategory = it },
                    onDetailCategory = { showDetailCategoryScreen = it },
                    onUndefinedTransactions = { showUndefinedScreen = true },
                    onSetBudget = { showDetailCategoryScreen = it },
                    onNavigateToBudgets = { scope.launch { pagerState.animateScrollToPage(1) } }
                )
                1 -> BudgetsTabContent(
                    allBudgets = allBudgets.filter { it.monthYear == String.format("%04d-%02d", selectedYear, selectedMonth + 1) },
                    categoryTotals = processedCategoryTotals,
                    selectedMonth = selectedMonth,
                    selectedYear = selectedYear,
                    onPreviousMonth = { if (selectedMonth == 0) { selectedMonth = 11; selectedYear-- } else selectedMonth-- },
                    onNextMonth = { if (selectedMonth == 11) { selectedMonth = 0; selectedYear++ } else selectedMonth++ },
                    onDeleteBudget = { budget -> scope.launch { budgetRepository.deleteBudget(budget.category) } },
                    onSaveBudget = { catId, amount -> scope.launch { budgetRepository.saveBudget(catId, amount, String.format("%04d-%02d", selectedYear, selectedMonth + 1)) } },
                    onDetailCategory = { showDetailCategoryScreen = it }
                )
            }
        }
    }
}
