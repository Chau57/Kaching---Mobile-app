package com.chulo.kaching

import android.app.Application
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.AuthRepository
import com.chulo.kaching.data.BudgetRepository
import com.chulo.kaching.data.PendingTransactionRepository
import com.chulo.kaching.data.SupabaseModule
import com.chulo.kaching.data.SyncManager
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.CategoryClassifierManager
import com.chulo.kaching.logic.CategoryLabelCollector
import com.chulo.kaching.logic.CategoryModelTrainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class KachingApplication : Application() {
    
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val authRepository: AuthRepository by lazy { AuthRepository() }
    val syncManager: SyncManager by lazy { SyncManager(database, authRepository) }
    val repository: TransactionRepository by lazy { TransactionRepository(database.transactionDao(), authRepository) }
    val budgetRepository: BudgetRepository by lazy { BudgetRepository(database.budgetDao(), authRepository) }
    val categoryLabelDao by lazy { database.categoryLabelDao() }
    val labelCollector: CategoryLabelCollector by lazy { CategoryLabelCollector(this, categoryLabelDao) }
    val categoryClassifier: CategoryClassifierManager by lazy { CategoryClassifierManager(this, categoryLabelDao) }
    val modelTrainer: CategoryModelTrainer by lazy { CategoryModelTrainer(this, categoryLabelDao) }
    val pendingRepository: PendingTransactionRepository by lazy {
        PendingTransactionRepository(database.pendingTransactionDao(), repository, authRepository)
    }

    var isPendingPopupShownThisSession = false

    override fun onCreate() {
        super.onCreate()
        instance = this
        SupabaseModule.initSessionManager(this)

        applicationScope.launch(Dispatchers.IO) {
            categoryClassifier.initialize()
            startSyncLoop()
        }
    }
    
    private suspend fun startSyncLoop() {
        while (true) {
            try {
                if (authRepository.currentUserId != null) {
                    syncManager.syncTransactions(this@KachingApplication)
                    syncManager.syncBudgets()
                    syncManager.syncPendingTransactions()
                    syncManager.syncGlobalLabels()

                    // Pending transactions: push local unsynced + pull remote
                    pendingRepository.syncUnsyncedToSupabase()
                    pendingRepository.pullFromSupabase()
                }
            } catch (_: Exception) { }
            delay(5 * 60 * 1000L)
        }
    }
    
    companion object {
        lateinit var instance: KachingApplication
            private set
    }
}
