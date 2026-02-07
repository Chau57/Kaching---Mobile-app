package com.chulo.kaching.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.compose_demo.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    categoryId: String,
    categoryName: String,
    categoryColor: Color,
    categoryIconResId: Int,
    monthlySpendingData: List<Pair<String, Long>>, // Last 6 months of spending
    existingBudget: Long? = null, // Existing budget for edit mode
    onBack: () -> Unit,
    onSave: (Long) -> Unit
) {
    // Handle back button press to return to DetailCategoryScreen
    BackHandler { onBack() }

    // Determine if we're in edit mode
    val isEditMode = existingBudget != null && existingBudget > 0

    // Initialize with existing budget if in edit mode - key on existingBudget to update when it loads
    var budgetText by remember(existingBudget) { mutableStateOf(if (isEditMode) existingBudget.toString() else "0") }
    var isBudgetFocused by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    val maxSpending = monthlySpendingData.maxOfOrNull { it.second } ?: 1L

    // Calculate average (excluding months with 0 spending)
    val nonZeroMonths = monthlySpendingData.filter { it.second > 0 }
    val averageSpending = if (nonZeroMonths.isNotEmpty()) nonZeroMonths.sumOf { it.second } / nonZeroMonths.size else 0L

    // For dashed line, use average (or max if no spending)
    val dashLineValue = if (averageSpending > 0) averageSpending else maxSpending
    // For bar height calculation, use the larger of dashLineValue or maxSpending
    val chartMaxValue = maxOf(dashLineValue, maxSpending)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        if (isEditMode) "Edit Budget" else "Create Budget",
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
                actions = {
                    // Actions removed (delete moved to DetailCategoryScreen)
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = BackgroundPrimary
                )
            )
        },
        bottomBar = {
            // Save Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        val budget = budgetText.replace(",", "").toLongOrNull() ?: 0L
                        if (budget > 0) {
                            onSave(budget)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (budgetText.isNotEmpty() && budgetText != "0") Primary else BackgroundGray200,
                        contentColor = if (budgetText.isNotEmpty() && budgetText != "0") Color.White else TextSecondary
                    ),
                    enabled = budgetText.isNotEmpty() && budgetText != "0" && (budgetText.replace(",", "").toLongOrNull() ?: 0L) > 0
                ) {
                    Text(
                        text = if (isEditMode) "Save Budget" else "Create Budget",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        containerColor = BackgroundPrimary
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Category Card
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
                    // Category Info
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(categoryColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = categoryIconResId),
                                contentDescription = null,
                                tint = categoryColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Category",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = categoryName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Budget Input - same style as AddExpenseScreen
                    Text(
                        text = "Monthly Budget*",
                        fontSize = 12.sp,
                        color = Expense
                    )

                    // Format amount like AddExpenseScreen
                    fun formatAmount(value: String): String {
                        if (value.isEmpty() || value == "0") return ""
                        val cleanString = value.filter { it.isDigit() }
                        return cleanString.toLongOrNull()?.let {
                            java.text.NumberFormat.getNumberInstance(java.util.Locale.GERMANY).format(it)
                        } ?: cleanString
                    }

                    OutlinedTextField(
                        value = formatAmount(budgetText),
                        onValueChange = { input ->
                            val clean = input.filter { it.isDigit() }
                            if (clean.length <= 15) {
                                budgetText = if (clean.isEmpty()) "0" else clean
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isBudgetFocused = focusState.isFocused
                            },
                        placeholder = {
                            Text("0", color = TextHint, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        },
                        suffix = { Text("đ", color = Expense, fontSize = 20.sp) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                            }
                        ),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Expense
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = Expense,
                            selectionColors = TextSelectionColors(
                                handleColor = Expense,
                                backgroundColor = Expense.copy(alpha = 0.3f)
                            )
                        ),
                        singleLine = true
                    )

                    // Amount Suggestions - only show when budget field is focused
                    if (isBudgetFocused && budgetText.isNotEmpty() && budgetText != "0") {
                        val currentVal = budgetText.toLongOrNull() ?: 0L
                        if (currentVal > 0) {
                            val suggestions = if (currentVal < 1000) {
                                listOf(currentVal * 1000, currentVal * 10000, currentVal * 100000)
                            } else {
                                listOf(currentVal * 10, currentVal * 100, currentVal * 1000)
                            }

                            // Filter out values >= 1 billion
                            val validSuggestions = suggestions.filter { it < 1_000_000_000L }

                            if (validSuggestions.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    validSuggestions.forEach { sugg ->
                                        SuggestionChip(
                                            onClick = { budgetText = sugg.toString() },
                                            label = { Text(formatAmount(sugg.toString())) },
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = Color.White,
                                                labelColor = Expense
                                            ),
                                            border = BorderStroke(1.dp, Expense.copy(alpha = 0.5f))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Spending Insight
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("💡", fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Check your spending statistics",
                    fontSize = 14.sp,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Spending Chart Card - exactly same style as DetailCategoryScreen month chart
            var selectedBarIndex by remember { mutableIntStateOf(monthlySpendingData.size - 1) }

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
                    val maxBarHeight = 100.dp
                    val tooltipAreaHeight = 50.dp
                    val labelAreaHeight = 35.dp
                    val totalHeight = maxBarHeight + tooltipAreaHeight + labelAreaHeight

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(totalHeight)
                            .padding(horizontal = 8.dp)
                    ) {
                        // Dashed Line (Background Layer) - represents average spending
                        if (chartMaxValue > 0 && dashLineValue > 0) {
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

                            // Average Spending Badge - positioned above the dashed line
                            Box(
                                modifier = Modifier
                                    .padding(start = 4.dp)
                                    .offset(y = (totalHeight - labelAreaHeight - dashLineBarHeight - 36.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Expense)
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = formatBudgetCompact(dashLineValue),
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        // Bars and Labels Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            monthlySpendingData.forEachIndexed { index, (label, amount) ->
                                val isSelected = selectedBarIndex == index
                                val hasSpending = amount > 0
                                val barPercent = if (chartMaxValue > 0) amount.toFloat() / chartMaxValue else 0f
                                val barHeight = maxBarHeight * barPercent

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clickable { selectedBarIndex = index },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    // Tooltip for selected column
                                    if (isSelected && hasSpending) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier.padding(bottom = 2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color.White)
                                                    .border(1.5.dp, Primary, RoundedCornerShape(6.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = formatBudgetCompact(amount),
                                                    fontSize = 11.sp,
                                                    color = Primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }

                                            Canvas(
                                                modifier = Modifier
                                                    .height(8.dp)
                                                    .width(2.dp)
                                            ) {
                                                drawLine(
                                                    color = Primary,
                                                    start = Offset(size.width / 2, 0f),
                                                    end = Offset(size.width / 2, size.height),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f),
                                                    strokeWidth = 2f
                                                )
                                            }
                                        }
                                    }

                                    // Bar
                                    if (hasSpending) {
                                        Box(
                                            modifier = Modifier
                                                .padding(horizontal = 2.dp)
                                                .width(36.dp)
                                                .height(barHeight)
                                                .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                                .background(if (isSelected) Primary else Primary.copy(alpha = 0.4f))
                                        )
                                    }

                                    // Label area
                                    Box(
                                        modifier = Modifier.height(labelAreaHeight),
                                        contentAlignment = Alignment.TopCenter
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                color = if (isSelected) Primary else TextSecondary,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Annotation text for Average dashed line - fixed 6 months
                    val averageText = "Average of the last 6 months with spending"
                    val annotatedText = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = Expense)) {
                            append("- - ")
                        }
                        withStyle(style = SpanStyle(color = TextSecondary)) {
                            append(averageText)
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

                    Spacer(modifier = Modifier.height(8.dp))

                    // Trend text - different for Total Budget vs category budget
                    val isTotalBudget = categoryId == com.chulo.kaching.data.Budget.TOTAL_BUDGET_CATEGORY
                    Text(
                        text = if (isTotalBudget) {
                            "Spending trend over the last 6 months"
                        } else {
                            "Spending trend for $categoryName over the last 6 months"
                        },
                        fontSize = 13.sp,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    )
                }
            }
        }
    }
}

private fun formatBudgetCompact(amount: Long): String {
    return when {
        amount >= 1000000 -> "${DecimalFormat("#.#").format(amount / 1000000.0)}M"
        amount >= 1000 -> "${DecimalFormat("#").format(amount / 1000)}K"
        else -> DecimalFormat("#,###").format(amount) + "đ"
    }
}

