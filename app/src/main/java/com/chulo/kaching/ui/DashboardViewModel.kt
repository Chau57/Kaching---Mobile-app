package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * ViewModel for Dashboard Fragment.
 * Provides balance, spending, and transaction data.
 */
class DashboardViewModel(private val repository: TransactionRepository) : ViewModel() {
    
    val totalBalance: StateFlow<Long> = repository.totalBalance
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    val monthlySpending: StateFlow<Long> = repository.getTotalSpendingThisMonth()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    val monthlyIncome: StateFlow<Long> = repository.getTotalIncomeThisMonth()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    val recentTransactions: StateFlow<List<Transaction>> = repository.getRecentTransactions(5)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val allTransactions: StateFlow<List<Transaction>> = repository.allTransactions
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val cashBalance: StateFlow<Long> = repository.getWalletBalance(com.chulo.kaching.data.WalletType.CASH)
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    val digitalBalance: StateFlow<Long> = repository.getWalletBalance(com.chulo.kaching.data.WalletType.DIGITAL)
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
}

/**
 * Factory for creating DashboardViewModel with repository dependency.
 */
class DashboardViewModelFactory(private val repository: TransactionRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
