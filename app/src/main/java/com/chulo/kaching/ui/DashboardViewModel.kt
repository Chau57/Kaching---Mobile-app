package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.BudgetRepository
import com.chulo.kaching.data.PendingTransactionRepository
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
 * Provides balance, spending, transaction data, and notifications.
 */
class DashboardViewModel(
    private val repository: TransactionRepository,
    private val budgetRepository: BudgetRepository? = null,
    private val pendingRepository: PendingTransactionRepository? = null
) : ViewModel() {
    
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

    // ==================== NOTIFICATIONS LOGIC ====================

    sealed class NotificationUiModel {
        data class PendingItem(val pendingTransaction: com.chulo.kaching.data.PendingTransaction) : NotificationUiModel()
        data class BudgetAlertItem(
            val category: String, 
            val spent: Long, 
            val limit: Long, 
            val key: String
        ) : NotificationUiModel()
    }

    private val _dismissedBudgetAlerts = MutableStateFlow<Set<String>>(emptySet())

    // Combine flows for notifications
    val notifications: StateFlow<List<NotificationUiModel>> = combine(
        pendingRepository?.getAllPendingFlow() ?: kotlinx.coroutines.flow.flowOf(emptyList()),
        budgetRepository?.allBudgets ?: kotlinx.coroutines.flow.flowOf(emptyList()),
        repository.allTransactions,
        _dismissedBudgetAlerts
    ) { arrayOfValues ->
        // Safe casting from the array of values provided by combine(vararg)
        @Suppress("UNCHECKED_CAST")
        val pendingList = arrayOfValues[0] as List<com.chulo.kaching.data.PendingTransaction>
        @Suppress("UNCHECKED_CAST")
        val budgets = arrayOfValues[1] as List<com.chulo.kaching.data.Budget>
        @Suppress("UNCHECKED_CAST")
        val transactions = arrayOfValues[2] as List<Transaction>
        @Suppress("UNCHECKED_CAST")
        val dismissedKeys = arrayOfValues[3] as Set<String>

        val items = mutableListOf<NotificationUiModel>()

        // 1. Pending Transactions
        items.addAll(pendingList.map { NotificationUiModel.PendingItem(it) })

        // 2. Budget Alerts
        val currentMonth = java.util.Calendar.getInstance().get(java.util.Calendar.MONTH)
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        
        // Calculate spending per category for current month
        val categorySpending = transactions
            .filter { hasTransactionInMonth(it.timestamp, currentMonth, currentYear) && it.isExpense }
            .groupBy { it.category }
            .mapValues { entry -> entry.value.sumOf { it.amount } }

        budgets.forEach { budget ->
            val spent = categorySpending[budget.category] ?: 0L
            if (spent > budget.amount) {
                // Generate key for this alert: category_month_year
                val key = "${budget.category}_${currentMonth}_${currentYear}"

                if (key !in dismissedKeys) {
                    items.add(NotificationUiModel.BudgetAlertItem(
                        category = budget.category,
                        spent = spent,
                        limit = budget.amount,
                        key = key
                    ))
                }
            }
        }

        items
    }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val notificationCount: StateFlow<Int> = notifications
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    fun updateDismissedBudgetAlerts(alerts: Set<String>) {
        _dismissedBudgetAlerts.value = alerts
    }
    
    private fun hasTransactionInMonth(timestamp: Long, month: Int, year: Int): Boolean {
        val calendar = java.util.Calendar.getInstance()
        calendar.timeInMillis = timestamp
        return calendar.get(java.util.Calendar.MONTH) == month && 
               calendar.get(java.util.Calendar.YEAR) == year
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

    fun approveTransaction(pending: com.chulo.kaching.data.PendingTransaction) {
        viewModelScope.launch {
            pendingRepository?.approveTransaction(pending)
        }
    }

    fun rejectTransaction(pending: com.chulo.kaching.data.PendingTransaction) {
        viewModelScope.launch {
            pendingRepository?.rejectTransaction(pending)
        }
    }

    fun approveAllTransactions() {
        viewModelScope.launch {
            pendingRepository?.getAllPending()?.forEach { pending ->
                pendingRepository.approveTransaction(pending) // This inserts to main repo and deletes from pending
            }
        }
    }

    fun rejectAllTransactions() {
        viewModelScope.launch {
            pendingRepository?.deleteAll()
        }
    }

    fun dismissBudgetAlert(context: android.content.Context, key: String) {
        com.chulo.kaching.util.UserPreferences.dismissBudgetAlert(context, key)
    }
}

/**
 * Factory for creating DashboardViewModel with repository dependency.
 */
class DashboardViewModelFactory(
    private val repository: TransactionRepository,
    private val budgetRepository: BudgetRepository? = null,
    private val pendingRepository: PendingTransactionRepository? = null
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DashboardViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DashboardViewModel(repository, budgetRepository, pendingRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
