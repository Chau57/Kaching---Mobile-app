package com.chulo.kaching.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.chulo.kaching.KachingApplication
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
        
        // Use shared repository instance from KachingApplication for proper user scoping
        val app = context.applicationContext as KachingApplication
        val repository = app.repository

        CoroutineScope(Dispatchers.IO).launch {
            for (sms in messages) {
                val sender = sms.originatingAddress ?: continue
                val body = sms.messageBody ?: continue
                
                // Try to parse the SMS
                val transaction = ParsingEngine.parseSMS(body, sender)
                if (transaction != null) {
                    // Insert only if not duplicate (userId will be added by repository)
                    repository.insertIfNotDuplicate(transaction)
                }
            }
        }
    }
}
