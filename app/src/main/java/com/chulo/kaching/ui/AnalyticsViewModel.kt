package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.CategoryTotal
import com.chulo.kaching.data.TransactionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for Analytics Fragment.
 * Provides category breakdown data for charts.
 */
class AnalyticsViewModel(private val repository: TransactionRepository) : ViewModel() {
    
    val monthlySpending: StateFlow<Long> = repository.getTotalSpendingThisMonth()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    val categoryTotals: StateFlow<List<CategoryTotal>> = repository.getSpendingByCategory()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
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
