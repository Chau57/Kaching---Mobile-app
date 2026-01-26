package com.chulo.kaching.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.data.WalletType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class WalletViewModel(
    private val repository: TransactionRepository,
    private val walletType: WalletType
) : ViewModel() {

    val walletBalance: StateFlow<Long> = repository.getWalletBalance(walletType)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val walletIncome: StateFlow<Long> = repository.getWalletIncome(walletType)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val walletExpense: StateFlow<Long> = repository.getWalletExpense(walletType)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    val walletTransactions: StateFlow<List<Transaction>> = repository.getWalletTransactions(walletType)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun adjustBalance(newBalance: Long) {
        // Launch a coroutine to handle the adjustment
        // This is a simplified logic: calculate diff and insert transaction
        viewModelScope.launch {
            // Get current balance synchronously or via flow (take 1)
            // Note: repository.totalBalance is flow. using data access in suspend function is better.
            // We assume repo exposes Dao or we just reuse flow value if we trust it's fresh.
            val current = walletBalance.value
            val diff = newBalance - current
            
            if (diff == 0L) return@launch
            
            val isExpense = diff < 0
            val amount = kotlin.math.abs(diff)
            
            val transaction = Transaction(
                amount = amount,
                content = "Balance Adjustment",
                category = "Other",
                isExpense = isExpense,
                source = com.chulo.kaching.data.TransactionSource.MANUAL,
                walletType = walletType,
                timestamp = System.currentTimeMillis()
            )
            
            repository.insert(transaction)
        }
    }
}

class WalletViewModelFactory(
    private val repository: TransactionRepository,
    private val walletType: WalletType
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(WalletViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return WalletViewModel(repository, walletType) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
