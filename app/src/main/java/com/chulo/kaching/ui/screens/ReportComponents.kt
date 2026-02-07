package com.chulo.kaching.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.CategoryTotal
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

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
    onPrevious: () -> Unit = {},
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

    // Main Date Display Card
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

                    when (selectedPeriod) {
                        ReportPeriod.DAY -> {
                            Text("Tap the calendar icon above to change date", fontSize = 12.sp, color = TextSecondary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundGray100)
                                    .clickable {
                                        DatePickerDialog(
                                            context,
                                            { _, _, _, _ ->
                                                onPeriodChange(selectedPeriod)
                                            },
                                            tempSelectedYear,
                                            tempSelectedMonth,
                                            Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
                                        ).show()
                                    }
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(currentDateText, fontWeight = FontWeight.Bold)
                            }
                        }

                        ReportPeriod.MONTH -> {
                            val monthNames = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                                    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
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
                            val currYear = Calendar.getInstance().get(Calendar.YEAR)
                            val years = (currYear - 5..currYear + 2).toList()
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

                            val weekDays = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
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

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val firstOfMonth = Calendar.getInstance().apply {
                                    set(tempSelectedYear, tempSelectedMonth, 1, 0, 0, 0)
                                    set(Calendar.MILLISECOND, 0)
                                }
                                val dow = firstOfMonth.get(Calendar.DAY_OF_WEEK)
                                val daysBack = if (dow == Calendar.SUNDAY) 6 else dow - 2
                                val gridStartCal = (firstOfMonth.clone() as Calendar).apply {
                                    add(Calendar.DAY_OF_YEAR, -daysBack)
                                }

                                for (weekOffset in 0..5) {
                                    val rowStartCal = (gridStartCal.clone() as Calendar).apply {
                                        add(Calendar.DAY_OF_YEAR, weekOffset * 7)
                                    }
                                    if (weekOffset > 0 && rowStartCal.get(Calendar.MONTH) != tempSelectedMonth && rowStartCal.get(Calendar.MONTH) != (tempSelectedMonth + 11) % 12) {
                                        continue
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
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
                                                    .clickable { onWeekStartChange(dayMillis) },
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
                            Spacer(Modifier.height(12.dp))
                            val wsCal = Calendar.getInstance().apply { timeInMillis = weekStart }
                            val sdf = SimpleDateFormat("dd MMM", Locale.ENGLISH)
                            val wsText = sdf.format(wsCal.time)
                            wsCal.add(Calendar.DAY_OF_YEAR, 6)
                            val weText = sdf.format(wsCal.time)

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
                            val df = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
                            Text("📅 Custom Date Range", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(BackgroundGray100)
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Primary.copy(alpha = 0.1f))
                                        .clickable {
                                            val cal = Calendar.getInstance().apply { timeInMillis = customStart }
                                            DatePickerDialog(context, { _, y, m, d ->
                                                val newStart = Calendar.getInstance().apply {
                                                    set(y, m, d, 0, 0, 0)
                                                    set(Calendar.MILLISECOND, 0)
                                                }.timeInMillis
                                                onCustomRangeChange(newStart, customEnd)
                                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                                        }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("From", fontSize = 10.sp, color = TextSecondary)
                                    Text(df.format(customStart), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Primary)
                                }
                                Text("→", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Primary, modifier = Modifier.padding(horizontal = 8.dp))
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Primary.copy(alpha = 0.1f))
                                        .clickable {
                                            val cal = Calendar.getInstance().apply { timeInMillis = customEnd }
                                            DatePickerDialog(context, { _, y, m, d ->
                                                val newEnd = Calendar.getInstance().apply {
                                                    set(y, m, d, 23, 59, 59)
                                                    set(Calendar.MILLISECOND, 999)
                                                }.timeInMillis
                                                onCustomRangeChange(customStart, newEnd)
                                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                                        }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("To", fontSize = 10.sp, color = TextSecondary)
                                    Text(df.format(customEnd), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Primary)
                                }
                            }

                            val daysDiff = ((customEnd - customStart) / (1000 * 60 * 60 * 24)).toInt()
                            Row(modifier = Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.Center) {
                                Text("📊 $daysDiff days selected", fontSize = 13.sp, color = Primary, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateSelected(tempSelectedDay, tempSelectedWeek, tempSelectedMonth, tempSelectedYear)
                        showPeriodDialog = false
                    },
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Primary).padding(horizontal = 12.dp)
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

@Composable
fun DonutChartCard(
    totalAmount: Long,
    categoryTotals: List<CategoryTotal>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit
) {
    val totalDisplayed = categoryTotals.sumOf { it.total }
    val chartDataList = remember(categoryTotals, totalDisplayed) {
        var currentAngle = -90f
        categoryTotals.map { item ->
            val sweep = if (totalDisplayed > 0) (item.total.toFloat() / totalDisplayed) * 360f else 0f
            val start = currentAngle
            currentAngle += sweep
            val catInfo = getCategoryById(item.category)
            var midAngle = start + sweep / 2
            while (midAngle < 0) midAngle += 360
            while (midAngle >= 360) midAngle -= 360
            val isLeft = midAngle > 90 && midAngle < 270

            ChartSliceData(
                category = item,
                startAngle = start,
                sweepAngle = sweep,
                color = catInfo.color,
                icon = catInfo.iconResId,
                emoji = catInfo.emoji,
                percentage = if (totalDisplayed > 0) (item.total.toFloat() / totalDisplayed * 100).roundToInt() else 0,
                isLeftSide = isLeft
            )
        }
    }

    val fixedDonutSize = 220.dp
    val maxItemsPerSide = maxOf(chartDataList.count { it.isLeftSide }, chartDataList.count { !it.isLeftSide })
    val labelItemHeight = 56.dp
    val labelSpacing = 6.dp
    val requiredLabelHeight = (maxItemsPerSide * labelItemHeight.value + (maxItemsPerSide - 1).coerceAtLeast(0) * labelSpacing.value).dp
    val chartHeight = maxOf(fixedDonutSize, requiredLabelHeight + 80.dp)
    val gradientBrush = Brush.horizontalGradient(colors = listOf(GradientStart, GradientEnd))

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Card(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp), shape = RoundedCornerShape(24.dp), elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)) {
            Box(modifier = Modifier.fillMaxWidth().background(gradientBrush).padding(vertical = 20.dp, horizontal = 24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Total Spending", style = MaterialTheme.typography.labelMedium, color = TextCard.copy(alpha = 0.8f), fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(formatCurrency(totalAmount), style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold, color = TextCard)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Box(modifier = Modifier.fillMaxWidth().height(chartHeight)) {
            DonutChartCustomLayout(slices = chartDataList, selectedCategory = selectedCategory, onCategorySelected = onCategorySelected)
        }
    }
}

@Composable
fun DonutChartCustomLayout(
    slices: List<ChartSliceData>,
    selectedCategory: String?,
    onCategorySelected: (String?) -> Unit,
    fixedDonutRadiusDp: Float = 80f
) {
    val density = LocalDensity.current
    val fixedRadiusPx = with(density) { fixedDonutRadiusDp.dp.toPx() }
    Layout(
        content = {
            slices.forEach { slice ->
                ChartLabelItem(slice = slice, onClick = { onCategorySelected(if (slice.category.category == selectedCategory) null else slice.category.category) })
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(slices, selectedCategory, fixedRadiusPx) {
                detectTapGestures { tapOffset ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val dx = tapOffset.x - center.x
                    val dy = tapOffset.y - center.y
                    val distance = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                    val donutThickness = fixedRadiusPx * 0.55f
                    val innerRadius = fixedRadiusPx - donutThickness / 2f
                    val outerRadius = fixedRadiusPx + donutThickness / 2f + with(density) { 6.dp.toPx() }

                    if (distance >= innerRadius && distance <= outerRadius) {
                        var angle = atan2(dy, dx) * (180f / PI.toFloat())
                        if (angle < 0) angle += 360f
                        for (slice in slices) {
                            var start = slice.startAngle
                            var end = start + slice.sweepAngle
                            while (start < 0) start += 360f
                            while (end < 0) end += 360f
                            if (if (start <= end) angle >= start && angle <= end else angle >= start || angle <= end) {
                                onCategorySelected(if (slice.category.category == selectedCategory) null else slice.category.category)
                                break
                            }
                        }
                    }
                }
            }
            .drawBehind {
                val center = Offset(size.width / 2f, size.height / 2f)
                val donutThickness = fixedRadiusPx * 0.55f
                slices.forEach { slice ->
                    val isSelected = slice.category.category == selectedCategory
                    val stroke = if (isSelected) donutThickness + 6.dp.toPx() else donutThickness
                    drawArc(color = slice.color, startAngle = slice.startAngle, sweepAngle = slice.sweepAngle, useCenter = false, topLeft = Offset(center.x - fixedRadiusPx, center.y - fixedRadiusPx), size = Size(fixedRadiusPx * 2, fixedRadiusPx * 2), style = Stroke(width = stroke, cap = StrokeCap.Butt))
                    val endAngleRad = (slice.startAngle + slice.sweepAngle) * (PI / 180).toFloat()
                    drawLine(color = Color.White, start = Offset(center.x + (fixedRadiusPx - stroke / 2) * cos(endAngleRad), center.y + (fixedRadiusPx - stroke / 2) * sin(endAngleRad)), end = Offset(center.x + (fixedRadiusPx + stroke / 2) * cos(endAngleRad), center.y + (fixedRadiusPx + stroke / 2) * sin(endAngleRad)), strokeWidth = 2.dp.toPx())
                }
            }
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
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
                val rad = (slice.startAngle + slice.sweepAngle / 2) * (PI / 180).toFloat()
                return height / 2f + sin(rad) * fixedRadiusPx
            }
            leftItems.sortBy { getProjectedY(it.second) }
            rightItems.sortBy { getProjectedY(it.second) }
            val vSpacing = with(density) { 4.dp.toPx() }
            var yCursorLeft = (height - (leftItems.sumOf { placeables[it.first].height } + (leftItems.size - 1).coerceAtLeast(0) * vSpacing)) / 2f
            leftItems.forEach { (i, _) -> val p = placeables[i]; p.place(0, yCursorLeft.toInt()); yCursorLeft += p.height + vSpacing }
            var yCursorRight = (height - (rightItems.sumOf { placeables[it.first].height } + (rightItems.size - 1).coerceAtLeast(0) * vSpacing)) / 2f
            rightItems.forEach { (i, _) -> val p = placeables[i]; p.place(width - p.width, yCursorRight.toInt()); yCursorRight += p.height + vSpacing }
        }
    }
}

@Composable
fun ChartLabelItem(slice: ChartSliceData, onClick: () -> Unit) {
    Column(horizontalAlignment = if (slice.isLeftSide) Alignment.Start else Alignment.End, modifier = Modifier.widthIn(max = 100.dp).clickable { onClick() }) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(slice.color.copy(alpha = 0.12f)).padding(horizontal = 6.dp, vertical = 3.dp)) {
            if (slice.icon != null) Icon(painter = painterResource(id = slice.icon), contentDescription = null, tint = slice.color, modifier = Modifier.size(14.dp)) else Text(slice.emoji, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(3.dp))
            Text("${slice.percentage}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = slice.color)
        }
        Text(text = getCategoryById(slice.category.category).name, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = TextSecondary, textAlign = if (slice.isLeftSide) TextAlign.Start else TextAlign.End, modifier = Modifier.padding(horizontal = 2.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CategoryBreakdownItem(category: CategoryTotal, isSelected: Boolean, onClick: () -> Unit, showDivider: Boolean = true) {
    val catInfo = getCategoryById(category.category)
    val isUndefined = category.category == "undefined" || category.category == "general"
    Column {
        Row(modifier = Modifier.fillMaxWidth().then(if (!isUndefined) Modifier.clickable { onClick() } else Modifier).then(if (isSelected) Modifier.border(1.5.dp, Primary, RoundedCornerShape(12.dp)) else Modifier).padding(vertical = 10.dp, horizontal = 14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(catInfo.color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Icon(painter = painterResource(id = catInfo.iconResId), contentDescription = null, tint = catInfo.color, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(14.dp))
                Text(text = catInfo.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold, color = if (isSelected) Primary else TextPrimary, fontSize = 16.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatCurrency(category.total), fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 16.sp)
                Box(modifier = Modifier.width(24.dp), contentAlignment = Alignment.CenterEnd) { if (!isUndefined) Text(">", fontSize = 16.sp, color = TextSecondary, fontWeight = FontWeight.Light) }
            }
        }
        if (showDivider) HorizontalDivider(color = Color(0xFFE8E8E8), thickness = 1.dp)
    }
}

@Composable
fun EmptyBreakdownState() {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("📊", fontSize = 48.sp)
        Spacer(modifier = Modifier.height(12.dp))
        Text("No spending data this month", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextHint)
    }
}

@Composable
fun SmartInsightBanner(insightText: String, onDismiss: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.horizontalGradient(listOf(GradientSmartInsightStart, GradientSmartInsightEnd))).padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Box(modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(PrimaryLight.copy(alpha = 0.5f)), contentAlignment = Alignment.Center) { Text("✨", fontSize = 16.sp) }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Smart Insight", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(insightText, fontSize = 12.sp, color = TextSecondary, lineHeight = 18.sp)
            }
            Icon(Icons.Default.Close, "Dismiss", tint = TextHint, modifier = Modifier.size(20.dp).clickable { onDismiss() })
        }
    }
}
