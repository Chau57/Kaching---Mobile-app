package com.chulo.kaching.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.Budget
import com.chulo.kaching.data.CategoryTotal
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun BudgetOverviewCard(
    categoryTotals: List<CategoryTotal>,
    budgets: List<Budget>,
    onCategoryClick: (String) -> Unit,
    onSetBudget: (String) -> Unit = onCategoryClick,
    onNavigateToBudgets: () -> Unit = {}
) {
    val validBudgets = budgets.filter {
        !it.category.equals("undefined", ignoreCase = true) &&
        !it.category.equals("general", ignoreCase = true)
    }
    val budgetedCategoryIds = validBudgets.map { it.category }.toSet()
    val unbudgetedCategories = categoryTotals.filter {
        it.category !in budgetedCategoryIds &&
        !it.category.equals("undefined", ignoreCase = true) &&
        !it.category.equals("general", ignoreCase = true)
    }
    val budgetedItems = validBudgets.map { budget ->
        Triple(
            budget.category,
            budget.amount,
            categoryTotals.find { it.category == budget.category }?.total ?: 0L
        )
    }

    if (budgetedItems.isEmpty() && unbudgetedCategories.isEmpty()) return

    val lazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val totalItems = budgetedItems.size + unbudgetedCategories.size

    Column {
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Spending Budget", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
            Box(
                modifier = Modifier.size(32.dp).clip(CircleShape).background(Color(0xFFE8F5E9))
                    .clickable { onNavigateToBudgets() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ChevronRight, "Go to Budgets", tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        LazyRow(
            state = lazyListState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(budgetedItems) { (id, b, s) -> BudgetItemCard(categoryId = id, budget = b, spent = s, onClick = { onCategoryClick(id) }) }
            items(unbudgetedCategories) { c -> CreateBudgetItemCard(categoryId = c.category, spent = c.total, onClick = { onCategoryClick(c.category) }, onSetBudget = { onSetBudget(c.category) }) }
        }
    }
}

@Composable
fun CreateBudgetItemCard(categoryId: String, spent: Long, onClick: () -> Unit, onSetBudget: () -> Unit = onClick) {
    val catInfo = getCategoryById(categoryId)
    Card(
        modifier = Modifier.width(160.dp).height(220.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
                Text(catInfo.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
                Spacer(modifier = Modifier.height(14.dp))
                Box(modifier = Modifier.size(85.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(color = Color(0xFFF5F5F5), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
                    }
                    Icon(painterResource(id = catInfo.iconResId), null, tint = Color.LightGray, modifier = Modifier.size(35.dp))
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("No budget set", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextSecondary)
            }
            Box(modifier = Modifier.fillMaxWidth().background(Color(0xFFE8F5E9)).clickable { onSetBudget() }.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Set now", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun BudgetItemCard(categoryId: String, budget: Long, spent: Long, onClick: () -> Unit) {
    val catInfo = getCategoryById(categoryId)
    val progress = (spent.toFloat() / budget).coerceIn(0f, 1f)
    val remaining = (budget - spent).coerceAtLeast(0L)
    val isOver = spent > budget
    Card(
        modifier = Modifier.width(160.dp).height(220.dp).clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        border = BorderStroke(1.dp, Color(0xFFF0F0F0))
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(top = 16.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Top) {
            Text(catInfo.name, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextPrimary, maxLines = 1)
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.size(85.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(color = Color(0xFFF5F5F5), startAngle = -90f, sweepAngle = 360f, useCenter = false, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
                    drawArc(color = if (isOver) Expense else catInfo.color, startAngle = -90f, sweepAngle = 360f * progress, useCenter = false, style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round))
                }
                Icon(painterResource(id = catInfo.iconResId), null, tint = if (isOver) Expense else catInfo.color, modifier = Modifier.size(35.dp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isOver) "Over Budget" else "Remaining", fontSize = 16.sp, color = if (isOver) Expense else TextSecondary)
                Text(if (isOver) formatCurrency(spent - budget) else formatCurrency(remaining), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = if (isOver) Expense else catInfo.color)
            }
        }
    }
}

@Composable
fun BudgetMonthHeader(selectedMonth: Int, selectedYear: Int, onPrevious: () -> Unit, onNext: () -> Unit) {
    val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.Transparent)) {
        Box(modifier = Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(Color(0xFF2E7D32).copy(alpha = 0.15f), Color(0xFF2E7D32).copy(alpha = 0.05f))), RoundedCornerShape(20.dp)).border(1.dp, Color(0xFF2E7D32).copy(alpha = 0.2f), RoundedCornerShape(20.dp)).padding(horizontal = 8.dp, vertical = 12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFF2E7D32).copy(alpha = 0.3f), CircleShape).clickable { onPrevious() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronLeft, "Previous Month", tint = Color(0xFF2E7D32), modifier = Modifier.size(24.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.CalendarToday, null, tint = Color(0xFF2E7D32), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${months[selectedMonth]} $selectedYear", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                }
                Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(Color.White).border(1.dp, Color(0xFF2E7D32).copy(alpha = 0.3f), CircleShape).clickable { onNext() }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.ChevronRight, "Next Month", tint = Color(0xFF2E7D32), modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
fun BudgetSummaryCard(totalBudget: Long, totalSpent: Long, hasDedicatedBudget: Boolean = false, onEditClick: () -> Unit = {}) {
    val progress = if (totalBudget > 0) (totalSpent.toFloat() / totalBudget).coerceIn(0f, 1f) else 0f
    val remaining = totalBudget - totalSpent
    val isOver = totalSpent > totalBudget
    Card(modifier = Modifier.fillMaxWidth().clickable { onEditClick() }, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = if (isOver) Color(0xFFFFF3F3) else Color(0xFFF0FFF4)), elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Total Budget", fontSize = 14.sp, color = TextSecondary)
                    Text(formatCurrency(totalBudget), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(if (isOver) "Over Budget" else "Remaining", fontSize = 14.sp, color = if (isOver) Expense else Income)
                    Text(formatCurrency(abs(remaining)), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (isOver) Expense else Income)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE0E0E0))) {
                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(if (isOver) Expense else Color(0xFF2E7D32)))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text("Spent ${formatCurrency(totalSpent)} of ${formatCurrency(totalBudget)} (${(progress * 100).toInt()}%)", fontSize = 12.sp, color = TextSecondary)
        }
    }
}

@Composable
fun BudgetListItem(categoryId: String, budgetAmount: Long, spentAmount: Long, onClick: () -> Unit, onDelete: () -> Unit = {}) {
    val cat = getCategoryById(categoryId)
    val progress = if (budgetAmount > 0) (spentAmount.toFloat() / budgetAmount).coerceIn(0f, 1f) else 0f
    val isOver = spentAmount > budgetAmount
    var showMenu by remember { mutableStateOf(false) }
    Card(modifier = Modifier.fillMaxWidth().clickable { onClick() }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(cat.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(id = cat.iconResId), cat.name, tint = cat.color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(cat.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary, modifier = Modifier.weight(1f))
                    Text("${formatCurrency(spentAmount)} / ${formatCurrency(budgetAmount)}", fontSize = 13.sp, color = if (isOver) Expense else TextSecondary)
                    Box {
                        IconButton(onClick = { showMenu = true }, modifier = Modifier.size(24.dp)) { Icon(Icons.Default.MoreVert, "More", tint = TextSecondary, modifier = Modifier.size(18.dp)) }
                        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                            DropdownMenuItem(text = { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Delete, null, tint = Expense, modifier = Modifier.size(18.dp)); Spacer(modifier = Modifier.width(8.dp)); Text("Delete", color = Expense) } }, onClick = { showMenu = false; onDelete() })
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFFE8E8E8))) {
                    Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().clip(RoundedCornerShape(3.dp)).background(if (isOver) Expense else cat.color))
                }
            }
        }
    }
}

@Composable
fun UnbudgetedListItem(categoryId: String, spentAmount: Long, onSetBudget: () -> Unit) {
    val cat = getCategoryById(categoryId)
    Card(modifier = Modifier.fillMaxWidth().clickable { onSetBudget() }, shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, Color(0xFFE0E0E0))) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(cat.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(painterResource(id = cat.iconResId), cat.name, tint = cat.color, modifier = Modifier.size(24.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(cat.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Text("Spent ${formatCurrency(spentAmount)}", fontSize = 13.sp, color = TextSecondary)
            }
            TextButton(onClick = onSetBudget, colors = ButtonDefaults.textButtonColors(contentColor = Color(0xFF2E7D32))) { Text("Set Budget", fontSize = 13.sp, fontWeight = FontWeight.Medium) }
        }
    }
}

@Composable
fun NewBudgetDialog(monthName: String, onDismiss: () -> Unit, onSave: (String, Long) -> Unit) {
    var selCat by remember { mutableStateOf<String?>(null) }
    var amountStr by remember { mutableStateOf("") }
    // Only show expense categories (exclude income, undefined, general, balance_adjustment, etc.)
    val expenseCategories = remember { 
        allCategories.values.filter { 
            it.id !in listOf(
                "salary", "bonus", "investment_return", "other_income", 
                "undefined", "general", "balance_adjustment", "other_expense", 
                "other", "action_more",
                // Income categories
                "business", "profit", "debt_collect", "subsidy", "investment_income"
            ) 
        } 
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Column { Text("New Budget", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextPrimary); Spacer(modifier = Modifier.height(4.dp)); Text("for $monthName", fontSize = 14.sp, color = TextSecondary) } },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Select Category", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Spacer(modifier = Modifier.height(12.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(4), modifier = Modifier.fillMaxWidth().height(200.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(expenseCategories.size) { i ->
                        val cat = expenseCategories[i]
                        CategoryItemView(category = CategoryItem(cat.id, cat.name, cat.iconResId, cat.emoji, cat.color), isSelected = selCat == cat.id, themeColor = Expense, onClick = { selCat = cat.id })
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text("Budget Amount", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = amountStr, onValueChange = { input -> val clean = input.filter { it.isDigit() }; if (clean.length <= 12) amountStr = clean }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("Enter amount") }, suffix = { Text("đ", color = Primary) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, shape = RoundedCornerShape(12.dp))
            }
        },
        confirmButton = { Button(onClick = { val a = amountStr.toLongOrNull() ?: 0L; if (selCat != null && a > 0) onSave(selCat!!, a) }, enabled = selCat != null && amountStr.isNotEmpty() && (amountStr.toLongOrNull() ?: 0L) > 0, colors = ButtonDefaults.buttonColors(containerColor = Primary)) { Text("Create Budget") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp)
    )
}

@Composable
fun CategoryPickerDialog(
    monthName: String,
    budgetedCategoryIds: Set<String> = emptySet(),
    hasTotalBudget: Boolean = false,
    onDismiss: () -> Unit,
    onCategorySelected: (categoryId: String) -> Unit
) {
    val expenseCategories = remember {
        allCategories.values.filter {
            it.id !in listOf(
                "salary", "bonus", "investment_return", "other_income",
                "profit", "debt_collect", "subsidy", "investment_income", "business",
                "undefined", "general", "balance_adjustment", "other_expense", "other", "action_more"
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Select Category", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text("for $monthName", fontSize = 14.sp, color = TextSecondary)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Card(
                    modifier = Modifier.fillMaxWidth().clickable {
                        onCategorySelected(Budget.TOTAL_BUDGET_CATEGORY)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = if (hasTotalBudget) Income.copy(alpha = 0.1f) else Primary.copy(alpha = 0.1f)),
                    border = BorderStroke(1.dp, if (hasTotalBudget) Income.copy(alpha = 0.3f) else Primary.copy(alpha = 0.3f))
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(if (hasTotalBudget) Income.copy(alpha = 0.2f) else Primary.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
                            Text("∑", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = if (hasTotalBudget) Income else Primary)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Budget", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(if (hasTotalBudget) "Edit total budget" else "Set budget for all expenses", fontSize = 12.sp, color = TextSecondary)
                        }
                        if (hasTotalBudget) Text("Edit", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Income)
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("Or select a category:", fontSize = 13.sp, color = TextSecondary)
                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier.fillMaxWidth().height(220.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(expenseCategories.size) { index ->
                        val category = expenseCategories[index]
                        val hasBudget = category.id in budgetedCategoryIds
                        Box {
                            CategoryItemView(
                                category = CategoryItem(category.id, category.name, category.iconResId, category.emoji, if (hasBudget) Income else category.color),
                                isSelected = hasBudget,
                                themeColor = if (hasBudget) Income else Expense,
                                onClick = { onCategorySelected(category.id); onDismiss() }
                            )
                            if (hasBudget) {
                                Box(modifier = Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp).size(16.dp).clip(CircleShape).background(Income), contentAlignment = Alignment.Center) {
                                    Text("✓", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) } },
        containerColor = Color.White,
        shape = RoundedCornerShape(20.dp)
    )
}

