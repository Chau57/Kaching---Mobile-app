package com.chulo.kaching.ui.screens

import androidx.compose.ui.graphics.Color
import com.chulo.kaching.data.CategoryTotal
import java.text.DecimalFormat

enum class ReportPeriod(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
    YEAR("Year"),
    CUSTOM("Custom")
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

fun formatCurrency(amount: Long): String {
    val formatter = DecimalFormat("#,###")
    return "${formatter.format(amount)}đ"
}
