package com.chulo.kaching

import android.app.Application
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.TransactionRepository

/**
 * Application class for Kaching.
 * Provides singleton access to database and repository.
 */
class KachingApplication : Application() {
    
    val database: AppDatabase by lazy { AppDatabase.getDatabase(this) }
    val repository: TransactionRepository by lazy { TransactionRepository(database.transactionDao()) }
    
    override fun onCreate() {
        super.onCreate()
        instance = this
    }
    
    companion object {
        lateinit var instance: KachingApplication
            private set
    }
}
