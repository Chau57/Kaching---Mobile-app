package com.chulo.kaching.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.compose_demo.Primary
import com.chulo.kaching.compose_demo.TextPrimary
import com.chulo.kaching.compose_demo.TextSecondary
import com.chulo.kaching.data.Budget
import com.chulo.kaching.data.CategoryTotal
import java.util.*

@Composable
fun BudgetsTabContent(
    allBudgets: List<Budget>,
    categoryTotals: List<CategoryTotal>,
    selectedMonth: Int,
    selectedYear: Int,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDeleteBudget: (Budget) -> Unit,
    onSaveBudget: (String, Long) -> Unit,
    onDetailCategory: (String) -> Unit
) {
    var showNewBudgetDialog by remember { mutableStateOf(false) }
    val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    // Filter categories that have spending but NO budget
    val budgetedCategoryIds = allBudgets.map { it.category }.toSet()
    val unbudgetedCategories = categoryTotals.filter {
        it.category !in budgetedCategoryIds &&
        !it.category.equals("undefined", ignoreCase = true) &&
        !it.category.equals("general", ignoreCase = true)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                BudgetMonthHeader(
                    selectedMonth = selectedMonth,
                    selectedYear = selectedYear,
                    onPrevious = onPreviousMonth,
                    onNext = onNextMonth
                )
            }

            val totalBudget = allBudgets.sumOf { it.amount }
            val totalSpent = allBudgets.sumOf { b -> categoryTotals.find { it.category == b.category }?.total ?: 0L }

            item {
                BudgetSummaryCard(totalBudget = totalBudget, totalSpent = totalSpent)
            }

            if (allBudgets.isNotEmpty()) {
                item {
                    Text("Monthly Budgets", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                items(allBudgets) { budget ->
                    val spent = categoryTotals.find { it.category == budget.category }?.total ?: 0L
                    BudgetListItem(
                        categoryId = budget.category,
                        budgetAmount = budget.amount,
                        spentAmount = spent,
                        onClick = { onDetailCategory(budget.category) },
                        onDelete = { onDeleteBudget(budget) }
                    )
                }
            }

            if (unbudgetedCategories.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Unbudgeted Spending", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                    Text("Categories with spending but no budget", fontSize = 12.sp, color = TextSecondary)
                }
                items(unbudgetedCategories) { category ->
                    UnbudgetedListItem(
                        categoryId = category.category,
                        spentAmount = category.total,
                        onSetBudget = { onDetailCategory(category.category) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(100.dp)) }
        }

        // Add Budget Button
        FloatingActionButton(
            onClick = { showNewBudgetDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).padding(bottom = 16.dp),
            containerColor = Primary,
            contentColor = Color.White
        ) {
            Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Add, "Add Budget")
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Budget", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showNewBudgetDialog) {
        NewBudgetDialog(
            monthName = "${months[selectedMonth]} $selectedYear",
            onDismiss = { showNewBudgetDialog = false },
            onSave = { catId, amount ->
                onSaveBudget(catId, amount)
                showNewBudgetDialog = false
            }
        )
    }
}
