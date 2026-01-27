package com.chulo.kaching.compose_demo

import android.app.DatePickerDialog
import android.content.Context
import com.chulo.kaching.R
import java.text.SimpleDateFormat
import java.util.*

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("'Today, 'dd/MM/yyyy", Locale.US)
    val today = Calendar.getInstance()
    val date = Calendar.getInstance().apply { timeInMillis = timestamp }
    
    return if (today.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR) &&
               today.get(Calendar.YEAR) == date.get(Calendar.YEAR)) {
        sdf.format(Date(timestamp))
    } else {
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(timestamp))
    }
}

fun showDatePicker(context: Context, currentDate: Long, isExpense: Boolean = true, onDateSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentDate }
    val themeResId = if (isExpense) R.style.ThemeOverlay_App_DatePicker_Expense else R.style.ThemeOverlay_App_DatePicker_Income
    
    DatePickerDialog(
        context,
        themeResId,
        { _, year, month, dayOfMonth ->
            val newCalendar = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }
            onDateSelected(newCalendar.timeInMillis)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}
