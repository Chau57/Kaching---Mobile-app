package com.chulo.kaching.services

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.data.Transaction
import com.chulo.kaching.data.TransactionRepository
import com.chulo.kaching.logic.CategoryClassifierManager
import com.chulo.kaching.logic.ParsingEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * NotificationListenerService for banking app notifications.
 * Automatically parses Momo, VCB, Techcombank, VietinBank notifications and saves transactions.
 * Uses AI (Gemini/TFLite) to classify transaction categories.
 */
class KachingNotificationService : NotificationListenerService() {
    
    companion object {
        private const val TAG = "KachingNotification"
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: TransactionRepository
    private lateinit var categoryClassifier: CategoryClassifierManager

    override fun onCreate() {
        super.onCreate()
        val app = application as KachingApplication
        repository = app.repository
        categoryClassifier = app.categoryClassifier
        Log.d(TAG, "NotificationListenerService created")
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
        
        Log.d(TAG, "Processing notification from $packageName: $title - $text")

        serviceScope.launch {
            processTransaction(title, text, packageName)
        }
    }

    /**
     * Process transaction with AI classification.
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
            val classifiedTransaction = classifyTransactionCategory(transaction)

            // Save to database
            val id = repository.insertIfNotDuplicate(classifiedTransaction)
            if (id > 0) {
                Log.d(TAG, "Transaction saved with ID: $id, category: ${classifiedTransaction.category}")

                // Record for training if AI was used
                if (classifiedTransaction.content.isNotBlank()) {
                    categoryClassifier.recordClassification(
                        inputText = classifiedTransaction.content,
                        finalCategoryId = getCategoryIdFromName(classifiedTransaction.category),
                        finalCategoryName = classifiedTransaction.category,
                        suggestedCategoryId = getCategoryIdFromName(classifiedTransaction.category),
                        classificationSource = CategoryClassifierManager.ClassificationSource.GEMINI,
                        confidence = 0.8f
                    )
                }
            } else {
                Log.d(TAG, "Transaction not saved (duplicate or error)")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error processing transaction", e)
        }
    }

    /**
     * Classify transaction category using AI.
     */
    private suspend fun classifyTransactionCategory(transaction: Transaction): Transaction {
        val content = transaction.content

        // Skip AI classification if content is too short
        if (content.length < 3) {
            return transaction
        }

        return try {
            val result = categoryClassifier.classifyTransaction(content)
            Log.d(TAG, "AI classification: ${result.categoryId} (${result.confidence}) for: $content")

            if (result.isConfident) {
                // Use AI classified category
                val categoryName = result.categoryName
                transaction.copy(category = categoryName)
            } else {
                // Keep original category from ParsingEngine
                transaction
            }
        } catch (e: Exception) {
            Log.e(TAG, "AI classification failed, using default", e)
            transaction
        }
    }

    /**
     * Convert category name to ID.
     */
    private fun getCategoryIdFromName(categoryName: String): String {
        return when (categoryName) {
            "Food & Dining" -> "food"
            "Transport" -> "transport"
            "Shopping" -> "shopping"
            "Entertainment" -> "entertainment"
            "Bills & Utilities" -> "bills"
            "Health" -> "health"
            "Education" -> "education"
            "Travel" -> "travel"
            "Beauty" -> "beauty"
            "Gifts" -> "gifts"
            "Pets" -> "pets"
            "Family" -> "family"
            else -> "general"
        }
    }
    
    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        // Not needed for our use case
    }
}
