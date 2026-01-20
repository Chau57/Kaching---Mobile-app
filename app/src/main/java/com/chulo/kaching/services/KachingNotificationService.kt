package com.chulo.kaching.services

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.ParsingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * NotificationListenerService for banking app notifications.
 * Automatically parses Momo, VCB, Techcombank notifications and saves transactions.
 */
class KachingNotificationService : NotificationListenerService() {
    
    private lateinit var repository: TransactionRepository
    
    override fun onCreate() {
        super.onCreate()
        val database = AppDatabase.getDatabase(applicationContext)
        repository = TransactionRepository(database.transactionDao())
    }
    
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName ?: return
        
        // Only process banking app notifications
        if (!ParsingEngine.isBankingApp(packageName)) return
        
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        
        if (title.isBlank() && text.isBlank()) return
        
        CoroutineScope(Dispatchers.IO).launch {
            val transaction = ParsingEngine.parseNotification(title, text, packageName)
            if (transaction != null) {
                repository.insertIfNotDuplicate(transaction)
            }
        }
    }
    
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed for our use case
    }
}
