package com.chulo.kaching

import android.app.Application
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.CategoryClassifierManager
import com.chulo.kaching.logic.CategoryLabelCollector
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
    val repository: TransactionRepository by lazy { TransactionRepository(database.transactionDao()) }
    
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

    override fun onCreate() {
        super.onCreate()
        instance = this

        // Initialize classifier in background
        applicationScope.launch(Dispatchers.IO) {
            categoryClassifier.initialize()
        }
    }
    
    companion object {
        lateinit var instance: KachingApplication
            private set
    }
}
