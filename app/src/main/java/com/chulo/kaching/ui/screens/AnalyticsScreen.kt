package com.chulo.kaching.ui.screens

import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.CategoryTotal
import com.chulo.kaching.ui.AnalyticsViewModel
import com.chulo.kaching.ui.AnalyticsViewModelFactory
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import java.util.*

// Report Period Options
enum class ReportPeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Custom")
}

@Composable
fun AnalyticsScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as KachingApplication
    val repository = app.repository
    
    val viewModel: AnalyticsViewModel = viewModel(
        factory = AnalyticsViewModelFactory(repository)
    )

    val spending by viewModel.monthlySpending.collectAsState()
    val categoryTotals by viewModel.categoryTotals.collectAsState()
    
    // Report Period State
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
    
    // Custom Range State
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
    
    // Smart Insight visibility
    var showInsight by remember { mutableStateOf(true) }
    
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
            java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH).format(cal.time)
        }
        ReportPeriod.WEEK -> {
            // Display range: Start - End
            val cal = Calendar.getInstance().apply { timeInMillis = weekStartMillis }
            val sdf = java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH)
            val startText = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 6)
            val endText = sdf.format(cal.time)
            "$startText - $endText"
        }
        ReportPeriod.MONTH -> "${months[selectedMonth]} $selectedYear"
        ReportPeriod.YEAR -> "$selectedYear"
        ReportPeriod.CUSTOM -> {
            val sdf = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH)
            "${sdf.format(customStartMillis)} - ${sdf.format(customEndMillis)}"
        }
    }
    
    // Use harmonious chart colors from KachingColors
    val chartColors = listOf(
        android.graphics.Color.parseColor("#FF7043"), // Deep Orange - Food
        android.graphics.Color.parseColor("#42A5F5"), // Blue - Transport
        android.graphics.Color.parseColor("#AB47BC"), // Purple - Shopping
        android.graphics.Color.parseColor("#26A69A"), // Teal - Bills
        android.graphics.Color.parseColor("#66BB6A"), // Green - Health
        android.graphics.Color.parseColor("#FFCA28")  // Amber - Entertainment
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundPrimary)
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        contentPadding = PaddingValues(bottom = 80.dp)
    ) {
        // ============== HEADER ==============
        item {
            Text(
                text = "✨ Financial Report ✨",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        
        // ============== PERIOD SELECTOR + DATE NAVIGATOR ==============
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
        
        // ============== SMART INSIGHT BANNER ==============
        if (showInsight) {
            item {
                SmartInsightBanner(
                    insightText = "Your dining expenses are 15% lower than last month. Good job sticking to the meal plan!",
                    onDismiss = { showInsight = false }
                )
            }
        }
        
        // ============== DONUT CHART CARD ==============
        item {
            DonutChartCard(
                totalAmount = spending,
                categoryTotals = categoryTotals
            )
        }
        
        // ============== CATEGORY BREAKDOWN HEADER ==============
        item {
            Text(
                text = "Category Breakdown",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        
        // ============== CATEGORY LIST ==============
        if (categoryTotals.isEmpty()) {
            item {
                EmptyBreakdownState()
            }
        } else {
            items(categoryTotals) { category ->
                CategoryBreakdownItem(category = category, totalSpending = spending)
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
    onPrevious: () -> Unit,
    onNext: () -> Unit,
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
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showPeriodDialog = true },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = currentDateText,
                    fontSize = 22.sp, // Larger for clarity
                    fontWeight = FontWeight.ExtraBold,
                    color = Primary // Highlight color
                )
                Text(
                    text = "${selectedPeriod.label} Report",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
            }
            
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(PrimaryLight.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarToday,
                    contentDescription = "Select Date Range",
                    tint = Primary,
                    modifier = Modifier.size(22.dp)
                )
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
                                            { _, year, month, day ->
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
                            val weekCalendar = remember { Calendar.getInstance() }
                            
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
                                    
                                    // Determine week number from the "representative" day (e.g., Thursday of this week)
                                    // Standard ISO approach
                                    val repDay = (rowStartCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 3) }
                                    val currentWeekNum = repDay.get(Calendar.WEEK_OF_YEAR)
                                    
                                    if (weekOffset > 0 && rowStartCal.get(Calendar.MONTH) != tempSelectedMonth && rowStartCal.get(Calendar.MONTH) != (tempSelectedMonth + 11)%12) {
                                        // Provide exit if we drifted far (simple check)
                                        // or just limit 5 rows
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
                            val wsText = java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH).format(wsCal.time)
                            wsCal.add(Calendar.DAY_OF_YEAR, 6)
                            val weText = java.text.SimpleDateFormat("dd MMM", java.util.Locale.ENGLISH).format(wsCal.time)
                            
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
                            val dateFormat = remember { java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.ENGLISH) }
                            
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
    categoryTotals: List<CategoryTotal>
) {
    // Calculate colors dynamically based on category names
    val dynamicColors = remember(categoryTotals) {
        categoryTotals.map { total ->
            val cat = com.chulo.kaching.adapters.CategoryGridAdapter.DEFAULT_CATEGORIES.find { 
                it.name.equals(total.category, ignoreCase = true) 
            }
            try {
                if (cat != null) android.graphics.Color.parseColor(cat.colorHex) 
                else android.graphics.Color.GRAY // Fallback
            } catch (e: Exception) {
                android.graphics.Color.GRAY
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Title
            Text(
                text = "Total Spending",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextHint
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Chart Container
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                contentAlignment = Alignment.Center
            ) {
                // Pie Chart
                if (categoryTotals.isNotEmpty()) {
                    AndroidView(
                        factory = { ctx ->
                            PieChart(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                description.isEnabled = false
                                legend.isEnabled = false // Disable legend, we have list below
                                isDrawHoleEnabled = true
                                holeRadius = 65f
                                transparentCircleRadius = 0f
                                setHoleColor(android.graphics.Color.WHITE)
                                setDrawEntryLabels(false)
                                setTouchEnabled(true)
                                animateY(800)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        update = { chart ->
                            val entries = categoryTotals.map { 
                                PieEntry(it.total.toFloat(), it.category) 
                            }
                            val dataSet = PieDataSet(entries, "").apply {
                                colors = dynamicColors
                                setDrawValues(false)
                                sliceSpace = 2f
                            }
                            chart.data = PieData(dataSet)
                            chart.invalidate()
                        }
                    )
                }
                
                // Center Amount Overlay
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = formatCurrency(totalAmount),
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "✨ Tracked",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MintDark
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Dynamic Legend
            DynamicLegend(categoryTotals = categoryTotals)
        }
    }
}

// ============== CATEGORY BREAKDOWN ITEM ==============
@Composable
fun CategoryBreakdownItem(category: CategoryTotal, totalSpending: Long) {
    // Use shared helper
    val catInfo = com.chulo.kaching.compose_demo.getCategoryById(category.category)
    val emoji = catInfo.emoji
    val categoryColor = catInfo.color
    val categoryName = catInfo.name
    val iconResId = catInfo.iconResId
    // Local lookdup logic removed in favor of shared helper above

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = BackgroundCard),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Emoji/Icon + Category Info
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Icon Box
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(categoryColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (iconResId != null) {
                        Icon(
                            painter = painterResource(id = iconResId),
                            contentDescription = null,
                            tint = categoryColor,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(emoji, fontSize = 20.sp)
                    }
                }
                
                Spacer(modifier = Modifier.width(12.dp))
                
                Column {
                    Text(
                        text = categoryName,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                        fontSize = 15.sp
                    )
                    val percentage = if (totalSpending > 0) (category.total.toFloat() / totalSpending * 100).toInt() else 0
                    Text(
                        text = "$percentage% • ${category.count} transactions",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }
            
            // Right: Amount only
            Text(
                text = formatCurrency(category.total),
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                fontSize = 16.sp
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

// ============== ADD CATEGORY BUTTON ==============
@Composable
fun DynamicLegend(categoryTotals: List<CategoryTotal>) {
    // Show top 6 categories in legend
    val topCategories = categoryTotals.take(6)
    
    // Rows of 3 items
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        val chunks = topCategories.chunked(3)
        chunks.forEach { rowItems ->
             Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                rowItems.forEachIndexed { index, item ->
                    // Lookup category dynamically for color match
                    val cat = com.chulo.kaching.adapters.CategoryGridAdapter.DEFAULT_CATEGORIES.find { 
                        it.name.equals(item.category, ignoreCase = true) 
                    }
                    val color = try {
                        if (cat != null) android.graphics.Color.parseColor(cat.colorHex) 
                        else android.graphics.Color.GRAY
                    } catch (e: Exception) { android.graphics.Color.GRAY }
                    
                    LegendItem(color = Color(color), label = item.category)
                    
                    if (index < rowItems.size - 1) Spacer(modifier = Modifier.width(16.dp))
                }
            }
        }
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp) // Slightly larger dot
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label, 
            fontSize = 13.sp, // Increased from 11.sp
            fontWeight = FontWeight.Bold,
            color = TextHint
        )
    }
}

// ============== HELPER FUNCTIONS ==============
// Local helpers removed to prefer shared CategoryHelper
// Use com.chulo.kaching.compose_demo.getCategoryById instead



fun formatCurrency(amount: Long): String {
    val formatter = java.text.DecimalFormat("#,###")
    return "${formatter.format(amount)}đ"
}

// Helper for Custom Week Range (Standard ISO-like but clipped to Year maybe?)
// User requested "Week 1 starts Jan 1".
// But UI is Mon-Sun.
// We'll return the standard week range for that Week Number.
fun getCustomWeekRange(year: Int, weekOfYear: Int): Pair<Long, Long> {
    val cal = Calendar.getInstance()
    cal.set(Calendar.YEAR, year)
    cal.set(Calendar.WEEK_OF_YEAR, weekOfYear)
    cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    
    val startMillis = cal.timeInMillis
    
    cal.add(Calendar.DAY_OF_YEAR, 6)
    cal.set(Calendar.HOUR_OF_DAY, 23)
    cal.set(Calendar.MINUTE, 59)
    cal.set(Calendar.SECOND, 59)
    cal.set(Calendar.MILLISECOND, 999)
    
    val endMillis = cal.timeInMillis
    
    return startMillis to endMillis
}

