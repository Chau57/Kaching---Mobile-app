package com.chulo.kaching.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.compose_demo.BackgroundPrimary
import com.chulo.kaching.compose_demo.TextPrimary
import com.chulo.kaching.data.Budget
import com.chulo.kaching.data.CategoryTotal
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReportTabContent(
    categoryTotals: List<CategoryTotal>,
    allBudgets: List<Budget>,
    selectedPeriod: ReportPeriod,
    onPeriodChange: (ReportPeriod) -> Unit,
    currentDateText: String,
    currentMonth: Int,
    currentYear: Int,
    currentWeek: Int,
    currentDay: Int,
    onDateSelected: (Int, Int, Int, Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    customStart: Long,
    customEnd: Long,
    onCustomRangeChange: (Long, Long) -> Unit,
    weekStart: Long,
    onWeekStartChange: (Long) -> Unit,
    totalSpending: Long,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    onDetailCategory: (String) -> Unit,
    onUndefinedTransactions: () -> Unit,
    onSetBudget: (String) -> Unit,
    onNavigateToBudgets: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ReportPeriodSelector(
                selectedPeriod = selectedPeriod,
                onPeriodChange = onPeriodChange,
                currentDateText = currentDateText,
                currentMonth = currentMonth,
                currentYear = currentYear,
                currentWeek = currentWeek,
                currentDay = currentDay,
                onDateSelected = onDateSelected,
                onPrevious = onPrevious,
                onNext = onNext,
                customStart = customStart,
                customEnd = customEnd,
                onCustomRangeChange = onCustomRangeChange,
                weekStart = weekStart,
                onWeekStartChange = onWeekStartChange
            )
        }

        item {
            DonutChartCard(
                totalAmount = totalSpending,
                categoryTotals = categoryTotals,
                selectedCategory = selectedCategory,
                onCategorySelected = onCategorySelected
            )
        }

        if (categoryTotals.isNotEmpty()) {
            itemsIndexed(categoryTotals) { index, category ->
                CategoryBreakdownItem(
                    category = category,
                    isSelected = selectedCategory == category.category,
                    onClick = {
                        if (category.category.equals("undefined", ignoreCase = true) ||
                            category.category.equals("general", ignoreCase = true)
                        ) {
                            onUndefinedTransactions()
                        } else {
                            onDetailCategory(category.category)
                        }
                    },
                    showDivider = index < categoryTotals.size - 1
                )
            }

            item {
                BudgetOverviewCard(
                    categoryTotals = categoryTotals,
                    budgets = allBudgets,
                    onCategoryClick = onDetailCategory,
                    onSetBudget = onSetBudget,
                    onNavigateToBudgets = onNavigateToBudgets
                )
            }
        }

        item { Spacer(modifier = Modifier.height(80.dp)) }
    }
}
