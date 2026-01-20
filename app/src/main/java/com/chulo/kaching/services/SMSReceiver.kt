package com.chulo.kaching.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.chulo.kaching.data.AppDatabase
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.ParsingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * BroadcastReceiver for incoming SMS messages.
 * Automatically parses bank SMS and saves transactions.
 */
class SMSReceiver : BroadcastReceiver() {
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (messages.isNullOrEmpty()) return
        
        // Get repository instance
        val database = AppDatabase.getDatabase(context)
        val repository = TransactionRepository(database.transactionDao())
        
        CoroutineScope(Dispatchers.IO).launch {
            for (sms in messages) {
                val sender = sms.originatingAddress ?: continue
                val body = sms.messageBody ?: continue
                
                // Try to parse the SMS
                val transaction = ParsingEngine.parseSMS(body, sender)
                if (transaction != null) {
                    // Insert only if not duplicate
                    repository.insertIfNotDuplicate(transaction)
                }
            }
        }
    }
}
