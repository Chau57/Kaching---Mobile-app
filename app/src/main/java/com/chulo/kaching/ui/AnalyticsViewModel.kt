package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.CategoryTotal
import com.chulo.kaching.data.TransactionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import java.util.Calendar

/**
 * ViewModel for Analytics Fragment.
 * Provides category breakdown data for charts with dynamic filtering.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AnalyticsViewModel(private val repository: TransactionRepository) : ViewModel() {
    
    // Default to current month
    private val _dateRange = MutableStateFlow<Pair<Long, Long>>(getDefaultMonthRange())
    
    // Transactions filtered by date range
    private val filteredTransactions = _dateRange.flatMapLatest { (start, end) ->
        repository.getByDateRange(start, end)
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    val monthlySpending: StateFlow<Long> = filteredTransactions.map { transactions ->
        transactions.filter { it.isExpense }.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    val categoryTotals: StateFlow<List<CategoryTotal>> = filteredTransactions.map { transactions ->
        transactions
            .filter { it.isExpense }
            .groupBy { it.category }
            .map { (category, list) ->
                CategoryTotal(
                    category = category,
                    total = list.sumOf { it.amount },
                    count = list.size
                )
            }
            .sortedByDescending { it.total }
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    
    fun setDateRange(start: Long, end: Long) {
        _dateRange.value = start to end
    }
    
    private fun getDefaultMonthRange(): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis
        
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val end = cal.timeInMillis
        return start to end
    }
}

/**
 * Factory for creating AnalyticsViewModel with repository dependency.
 */
class AnalyticsViewModelFactory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AnalyticsViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return AnalyticsViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
