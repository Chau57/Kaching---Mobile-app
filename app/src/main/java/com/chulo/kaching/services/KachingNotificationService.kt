package com.chulo.kaching.services

import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.data.PendingTransaction
import com.chulo.kaching.data.PendingTransactionRepository
import com.chulo.kaching.logic.CategoryClassifierManager
import com.chulo.kaching.logic.ParsingEngine
import com.chulo.kaching.ui.TransactionApprovalActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * NotificationListenerService for banking app notifications.
 * Automatically parses Momo, VCB, Techcombank, VietinBank notifications.
 * Saves to PENDING transactions for user approval before adding to main list.
 * Shows an in-app popup dialog to Accept/Decline the transaction.
 * Uses AI (Gemini/TFLite) to classify transaction categories.
 */
class KachingNotificationService : NotificationListenerService() {
    
    companion object {
        private const val TAG = "KachingNotification"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var pendingRepository: PendingTransactionRepository
    private lateinit var categoryClassifier: CategoryClassifierManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private var isConnected = false

    override fun onCreate() {
        super.onCreate()
        try {
            val app = application as KachingApplication
            pendingRepository = app.pendingRepository
            categoryClassifier = app.categoryClassifier
            Log.d(TAG, "NotificationListenerService created")
        } catch (e: Exception) {
            Log.e(TAG, "Error initializing service", e)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        isConnected = true
        Log.d(TAG, "NotificationListenerService connected")
    }

    override fun onListenerDisconnected() {
        isConnected = false
        Log.d(TAG, "NotificationListenerService disconnected")
        // Request rebind
        requestRebind(android.content.ComponentName(this, KachingNotificationService::class.java))
    }

    override fun onDestroy() {
        super.onDestroy()
        isConnected = false
        serviceScope.cancel()
        Log.d(TAG, "NotificationListenerService destroyed")
    }
    
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!isConnected) return
        
        val packageName = sbn.packageName ?: return
        
        // Only process banking app notifications
        if (!ParsingEngine.isBankingApp(packageName)) return
        
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return
        
        val title = extras.getCharSequence("android.title")?.toString() ?: ""
        val text = extras.getCharSequence("android.text")?.toString() ?: ""
        
        if (title.isBlank() && text.isBlank()) return
        
        Log.d(TAG, "Processing notification from $packageName: $title - $text")

        serviceScope.launch {
            processTransaction(title, text, packageName)
        }
    }

    /**
     * Process transaction with AI classification.
     * Saves to PENDING transactions for user approval.
     * Shows an in-app popup dialog for Accept/Decline.
     */
    private suspend fun processTransaction(title: String, text: String, packageName: String) {
        try {
            // Parse basic transaction info
            val transaction = ParsingEngine.parseNotification(title, text, packageName)
            if (transaction == null) {
                Log.d(TAG, "Failed to parse notification")
                return
            }

            Log.d(TAG, "Parsed transaction: amount=${transaction.amount}, content=${transaction.content}")

            // Use AI to classify category based on content
            val classifiedCategory = classifyTransactionCategory(transaction.content)

            // Create PendingTransaction for user approval
            val pendingTransaction = PendingTransaction(
                amount = transaction.amount,
                content = transaction.content,
                category = classifiedCategory ?: transaction.category,
                timestamp = transaction.timestamp,
                source = transaction.source,
                rawBody = "$title\n$text",
                isExpense = transaction.isExpense,
                detectedAt = System.currentTimeMillis()
            )

            // Save to pending table and get the inserted ID
            // Pass applicationContext for userId fallback when auth session is not active
            val insertedId = pendingRepository.addPending(pendingTransaction, applicationContext)

            // If insertedId is -1, no user is logged in - skip showing dialog
            if (insertedId < 0) {
                Log.d(TAG, "No user logged in, skipping pending transaction")
                return
            }

            Log.d(TAG, "Transaction saved to PENDING with ID: $insertedId, category: ${pendingTransaction.category}")

            // Show in-app approval dialog (must run on main thread)
            mainHandler.post {
                showApprovalDialog(
                    transactionId = insertedId.toInt(),
                    amount = pendingTransaction.amount,
                    content = pendingTransaction.content,
                    category = pendingTransaction.category,
                    isExpense = pendingTransaction.isExpense,
                    timestamp = pendingTransaction.timestamp
                )
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error processing transaction", e)
        }
    }

    /**
     * Launch the in-app approval dialog Activity.
     */
    private fun showApprovalDialog(
        transactionId: Int,
        amount: Long,
        content: String,
        category: String,
        isExpense: Boolean,
        timestamp: Long
    ) {
        try {
            val intent = Intent(this, TransactionApprovalActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(TransactionApprovalActivity.EXTRA_TRANSACTION_ID, transactionId)
                putExtra(TransactionApprovalActivity.EXTRA_AMOUNT, amount)
                putExtra(TransactionApprovalActivity.EXTRA_CONTENT, content)
                putExtra(TransactionApprovalActivity.EXTRA_CATEGORY, category)
                putExtra(TransactionApprovalActivity.EXTRA_IS_EXPENSE, isExpense)
                putExtra(TransactionApprovalActivity.EXTRA_TIMESTAMP, timestamp)
            }
            
            // startActivity(intent) // Commented out to satisfy "Only show once on app startup" requirement
            Log.d(TAG, "New pending transaction recorded. Activity launch suppressed as per user preference.")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to show approval dialog", e)
        }
    }

    /**
     * Classify transaction category using AI.
     * Returns category name or null if classification failed/not confident.
     */
    private suspend fun classifyTransactionCategory(content: String): String? {
        // Skip AI classification if content is too short
        if (content.length < 3) {
            return null
        }

        return try {
            val result = categoryClassifier.classifyTransaction(content)
            Log.d(TAG, "AI classification: ${result.categoryId} (${result.confidence}) for: $content")

            if (result.isConfident) {
                result.categoryName
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "AI classification failed, using default", e)
            null
        }
    }
    
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed for our use case
    }
}

