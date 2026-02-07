package com.chulo.kaching

import android.app.Application
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.BudgetRepository
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.CategoryClassifierManager
import com.chulo.kaching.logic.CategoryLabelCollector
import com.chulo.kaching.logic.CategoryModelTrainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Application class for Kaching.
 * Provides singleton access to database, repository, and category classifier.
 */
class KachingApplication : Application() {
    
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    
    // Auth & Sync
    val authRepository: com.chulo.kaching.data.AuthRepository by lazy { com.chulo.kaching.data.AuthRepository() }
    val syncManager: com.chulo.kaching.data.SyncManager by lazy { 
        com.chulo.kaching.data.SyncManager(database, authRepository) 
    }
    
    val repository: TransactionRepository by lazy { TransactionRepository(database.transactionDao(), authRepository) }
    
    /** Budget Repository for managing category budgets */
    val budgetRepository: BudgetRepository by lazy { BudgetRepository(database.budgetDao(), authRepository) }

    /** Category Label DAO for ML training data */
    val categoryLabelDao by lazy { database.categoryLabelDao() }

    /** Category Label Collector for training data */
    val labelCollector: CategoryLabelCollector by lazy {
        CategoryLabelCollector(this, categoryLabelDao)
    }

    /** Category Classifier Manager (Gemini + TFLite) */
    val categoryClassifier: CategoryClassifierManager by lazy {
        CategoryClassifierManager(this, categoryLabelDao)
    }

    /** Category Model Trainer for preparing ML training data */
    val modelTrainer: CategoryModelTrainer by lazy {
        CategoryModelTrainer(this, categoryLabelDao)
    }

    /** Pending Transaction Repository */
    val pendingRepository: com.chulo.kaching.data.PendingTransactionRepository by lazy {
        com.chulo.kaching.data.PendingTransactionRepository(database.pendingTransactionDao(), repository, authRepository)
    }

    /** Session flag to ensure pending popup only shows once per app startup */
    var isPendingPopupShownThisSession = false

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialize logic in background
        applicationScope.launch(Dispatchers.IO) {
            categoryClassifier.initialize()
            
            // Start background sync loop
            startSyncLoop()
        }
    }
    
    private suspend fun startSyncLoop() {
        while (true) {
            try {
                if (authRepository.currentUserId != null) {
                    syncManager.syncTransactions(this@KachingApplication)
                    syncManager.syncBudgets()
                    syncManager.syncGlobalLabels()

                    // Pending transactions: push local unsynced + pull remote
                    pendingRepository.syncUnsyncedToSupabase()
                    pendingRepository.pullFromSupabase()
                }
            } catch (e: Exception) {
                // Ignore sync errors and retry later
            }
            // Sync every 5 minutes
            kotlinx.coroutines.delay(5 * 60 * 1000L)
        }
    }
    
    companion object {
        lateinit var instance: KachingApplication
            private set
    }
}
