package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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

    val uncategorizedCount: StateFlow<Int> = repository.allTransactions
        .map { list -> 
            list.count { 
                it.category.equals("Undefined", ignoreCase = true) || 
                it.category.equals("General", ignoreCase = true) 
            } 
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    // New Transactions Badge Count
    private val _lastViewedTimestamp = MutableStateFlow(0L)
    private val _viewedTransactionIds = MutableStateFlow<Set<Int>>(emptySet())

    val newTransactionsCount: StateFlow<Int> = combine(
        repository.allTransactions,
        _lastViewedTimestamp,
        _viewedTransactionIds
    ) { transactions, lastViewed, viewedIds ->
        transactions.count { it.timestamp > lastViewed && it.id !in viewedIds }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)

    /**
     * Update the last viewed timestamp (called when NewTransactionsScreen is opened)
     */
    fun updateLastViewedTimestamp(timestamp: Long) {
        _lastViewedTimestamp.value = timestamp
    }

    /**
     * Update the viewed transaction IDs set
     */
    fun updateViewedTransactionIds(ids: Set<Int>) {
        _viewedTransactionIds.value = ids
    }

    /**
     * Refresh the new transactions count by setting current timestamp
     */
    fun markTransactionsAsViewed() {
        _lastViewedTimestamp.value = System.currentTimeMillis()
    }

    fun adjustBalance(type: com.chulo.kaching.data.WalletType, newBalance: Long) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val currentBalance = if (type == com.chulo.kaching.data.WalletType.DIGITAL) digitalBalance.value else cashBalance.value
            val diff = newBalance - currentBalance
            if (diff != 0L) {
                val isExpense = diff < 0
                val amount = kotlin.math.abs(diff)
                val transaction = Transaction(
                    id = 0,
                    amount = amount,
                    category = "balance_adjustment",
                    content = "Manual Correction",
                    source = com.chulo.kaching.data.TransactionSource.MANUAL,
                    isExpense = isExpense,
                    timestamp = System.currentTimeMillis(),
                    walletType = type
                )
                repository.insert(transaction)
            }
        }
    }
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
