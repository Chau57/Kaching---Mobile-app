package com.chulo.kaching.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.logic.CategoryClassifierManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import androidx.compose.ui.graphics.Color

/**
 * Add Expense Activity - Jetpack Compose with CategoryPicker integration.
 */
class AddExpenseActivity : AppCompatActivity() {

    private var editingTransactionId = -1

    // State for selected category from bottom sheet (Compose observes this)
    private val selectedCategoryFromPicker = mutableStateOf<CategoryItem?>(null)

    // Date and transaction type (optional synchronization with Compose)
    private val selectedDate: Calendar = Calendar.getInstance()
    private var isExpense = true

    // Auto-classify state
    // removed automatic toggle state
    // private val isAutoClassifyEnabled = mutableStateOf(false) 
    // private var autoClassifyJob: Job? = null

    // Last auto-classify suggestion metadata (used for recording training labels)
    private var suggestedCategoryId: String? = null
    private var classificationSource: CategoryClassifierManager.ClassificationSource = CategoryClassifierManager.ClassificationSource.FALLBACK
    private var classificationConfidence: Float = 0f

    // Exposed classification result state so Compose can read it (optional)
    private val classificationResultState = mutableStateOf<AIClassificationResult?>(null)

    private val categoryClassifier by lazy {
        (application as KachingApplication).categoryClassifier
    }

    companion object {
        const val EXTRA_TRANSACTION_ID = "extra_transaction_id"
        const val EXTRA_AMOUNT = "extra_amount"
        const val EXTRA_NOTE = "extra_note"
        const val EXTRA_CATEGORY = "extra_category"
        const val EXTRA_TIMESTAMP = "extra_timestamp"
        const val EXTRA_IS_EXPENSE = "extra_is_expense"
        const val EXTRA_WALLET_TYPE = "extra_wallet_type"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Check for edit mode
        editingTransactionId = intent.getIntExtra(EXTRA_TRANSACTION_ID, -1)

        val editData = if (editingTransactionId != -1) {
            EditTransactionData(
                id = editingTransactionId.toLong(),
                amount = intent.getLongExtra(EXTRA_AMOUNT, 0),
                note = intent.getStringExtra(EXTRA_NOTE) ?: "",
                categoryId = mapCategoryNameToId(intent.getStringExtra(EXTRA_CATEGORY) ?: "General"),
                isExpense = intent.getBooleanExtra(EXTRA_IS_EXPENSE, true),
                timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis()),
                walletType = try {
                    WalletType.valueOf(intent.getStringExtra(EXTRA_WALLET_TYPE) ?: "CASH")
                } catch (e: Exception) { WalletType.CASH }
            )
        } else {
            // Check for pre-filled data (e.g. from OCR/Voice) for NEW transactions
            val preFilledAmount = intent.getLongExtra(EXTRA_AMOUNT, 0)
            val preFilledNote = intent.getStringExtra(EXTRA_NOTE)
            
            if (preFilledAmount > 0 || preFilledNote?.isNotEmpty() == true) {
                EditTransactionData(
                    id = 0, // 0 indicates new transaction
                    amount = preFilledAmount,
                    note = preFilledNote ?: "",
                    categoryId = mapCategoryNameToId(intent.getStringExtra(EXTRA_CATEGORY) ?: "General"),
                    isExpense = intent.getBooleanExtra(EXTRA_IS_EXPENSE, true),
                    timestamp = System.currentTimeMillis(),
                    walletType = WalletType.CASH
                )
            } else {
                null
            }
        }

        setContent {
            val externalCategory by selectedCategoryFromPicker
            val classificationResult by classificationResultState

            KachingComposeTheme {
                AddExpenseScreen(
                    onClose = { finish() },
                    onSave = { amount, note, categoryId, isExpenseArg, timestamp, walletType ->
                        // respect Compose-provided isExpenseArg (Compose might toggle type)
                        saveTransaction(amount, note, categoryId, isExpenseArg, timestamp, walletType)
                    },
                    onShowCategoryPicker = { isExpenseArg ->
                        // show the legacy bottom sheet picker
                        showCategoryPicker(isExpenseArg)
                    },

                    // New optional callbacks for Compose -> Activity integration (Compose screen should be updated to
                    // invoke these when user toggles auto-classify, types description, or requests classify now).
                    onAutoClassifyToggle = { enabled, currentText ->
                        onAutoClassifyToggle(enabled, currentText)
                    },
                    onDescriptionChanged = { text ->
                        onDescriptionChanged(text)
                    },
                    onRequestClassifyNow = { text ->
                        lifecycleScope.launch { triggerAutoClassify(text, allowGemini = true) }
                    },
                    onDelete = {
                        if (editingTransactionId != -1) {
                            lifecycleScope.launch(Dispatchers.IO) {
                                (application as KachingApplication).repository.deleteById(editingTransactionId)
                                withContext(Dispatchers.Main) {
                                    Toast.makeText(this@AddExpenseActivity, "Deleted transaction", Toast.LENGTH_SHORT).show()
                                    finish()
                                }
                            }
                        }
                    },
                    isAIEnabled = categoryClassifier.isGeminiConfigured() || categoryClassifier.isTFLiteModelReady(),
                    initialEditData = editData,
                    externalSelectedCategory = externalCategory,
                    classificationResult = classificationResult, // Pass current result to Compose UI
                    onCurrentCategoryChanged = { categoryItem ->
                        // Sync state back to Activity so re-selection in Picker works correctly
                        selectedCategoryFromPicker.value = categoryItem
                    }
                )

                // New Category Dialog
                val shouldShowNewCategoryDialog by showNewCategoryDialog
                val isExpenseForDialog by isExpenseForNewCategory
                if (shouldShowNewCategoryDialog) {
                    com.chulo.kaching.ui.screens.NewCategoryDialog(
                        onDismiss = { showNewCategoryDialog.value = false },
                        onSave = { customCategory ->
                            // Save to Room and sync to Supabase
                            lifecycleScope.launch(Dispatchers.IO) {
                                try {
                                    val app = application as KachingApplication
                                    val db = com.chulo.kaching.data.AppDatabase.getDatabase(app)
                                    
                                    android.util.Log.d("AddExpense", "Saving custom category: ${customCategory.name}, id=${customCategory.id}")
                                    
                                    // Save to local Room database
                                    db.customCategoryDao().insert(customCategory)
                                    
                                    android.util.Log.d("AddExpense", "Category saved to Room successfully")
                                    
                                    // Verify it was saved
                                    val saved = db.customCategoryDao().getById(customCategory.id)
                                    android.util.Log.d("AddExpense", "Verification: saved category = ${saved?.name ?: "NULL"}")
                                    
                                    // Sync to Supabase
                                    try {
                                        app.syncManager.syncCustomCategories(this@AddExpenseActivity)
                                        android.util.Log.d("AddExpense", "Synced to Supabase")
                                    } catch (e: Exception) {
                                        android.util.Log.e("AddExpense", "Failed to sync custom category to Supabase", e)
                                    }
                                    
                                    withContext(Dispatchers.Main) {
                                        // Convert to CategoryItem and select it
                                        val color = try {
                                            Color(android.graphics.Color.parseColor(customCategory.colorHex))
                                        } catch (e: Exception) { Color.Gray }
                                        
                                        val categoryItem = CategoryItem(
                                            id = customCategory.id,
                                            name = customCategory.name,
                                            iconResId = customCategory.iconResId,
                                            iconEmoji = customCategory.iconEmoji,
                                            color = color
                                        )
                                        selectedCategoryFromPicker.value = categoryItem
                                        showNewCategoryDialog.value = false
                                        Toast.makeText(this@AddExpenseActivity, "✅ Category created: ${customCategory.name}", Toast.LENGTH_SHORT).show()
                                    }
                                } catch (e: Exception) {
                                    android.util.Log.e("AddExpense", "FAILED to save custom category", e)
                                    withContext(Dispatchers.Main) {
                                        Toast.makeText(this@AddExpenseActivity, "❌ Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
                                        showNewCategoryDialog.value = false
                                    }
                                }
                            }
                        },
                        initialIsExpense = isExpenseForDialog
                    )
                }
            }
        }
    }

    /**
     * Show category picker bottom sheet. Preserves existing behavior converting adapter Category to Compose CategoryItem.
     */
    private val showNewCategoryDialog = mutableStateOf(false)
    private val isExpenseForNewCategory = mutableStateOf(true)

    private fun showCategoryPicker(isExpense: Boolean) {
        val bottomSheet = CategoryPickerBottomSheet.newInstance(isExpense)
        bottomSheet.setOnCategorySelectedListener { category ->
            // Convert from CategoryGridAdapter.Category to Compose CategoryItem
            val composeCategory = mapToComposeCategory(category)
            selectedCategoryFromPicker.value = composeCategory
        }
        bottomSheet.setOnAddCustomClickListener {
            isExpenseForNewCategory.value = isExpense
            showNewCategoryDialog.value = true
        }
        bottomSheet.show(supportFragmentManager, CategoryPickerBottomSheet.TAG)
    }

    private fun mapToComposeCategory(category: CategoryGridAdapter.Category): CategoryItem {
        val iconResId = category.iconResId ?: when (category.id) {
            "dining" -> R.drawable.ic_cat_dining
            "shopping" -> R.drawable.ic_cat_bag
            "transport" -> R.drawable.ic_cat_car
            "bills" -> R.drawable.ic_cat_receipt
            "entertainment" -> R.drawable.ic_cat_movie
            "health" -> R.drawable.ic_cat_heart
            "education" -> R.drawable.ic_cat_graduation
            "family" -> R.drawable.ic_cat_people
            "beauty" -> R.drawable.ic_cat_beautify
            else -> R.drawable.ic_cat_grid // default
        }

        val color = try {
            Color(android.graphics.Color.parseColor(category.colorHex))
        } catch (e: Exception) {
            Peach // Fallback (from compose_demo theme)
        }

        return CategoryItem(
            id = category.id,
            name = category.name,
            iconResId = iconResId,
            color = color
        )
    }

    private fun mapCategoryNameToId(categoryName: String): String {
        // Direct match first
        val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.name.equals(categoryName, ignoreCase = true) }
        if (category != null) {
            // Map "general" to "undefined" because AddExpenseScreen doesn't have "general"
            return if (category.id == "general") "undefined" else category.id
        }

        // Fuzzy / Known variations
        return when (categoryName.lowercase()) {
            "food & dining", "food", "dining" -> "dining"
            "transportation", "transport" -> "transport"
            "bills & utilities", "utilities", "bills" -> "bills"
            "healthcare", "medical", "health" -> "health"
            "learning", "education" -> "education"
            "personal care", "beauty" -> "beauty"
            "gift", "shopping" -> "shopping"
            "housing" -> "housing"
            "family" -> "family"
            "salary" -> "salary"
            "bonus" -> "bonus"
            "business" -> "business"
            "invest", "investment" -> "invest"
            "debt", "repayment", "debt collection" -> "debt_collect"
            "subsidy", "allowance" -> "subsidy"
            "profit", "interest" -> "profit"
            "balance adjustment", "balance_adjustment" -> "balance_adjustment"
            // Ensure fallback is "undefined" which exists in the Screen
            else -> "undefined"
        }
    }

    /**
     * Perform classification using CategoryClassifierManager but adapt to Activity lifecycle and error handling.
     * Returns an AIClassificationResult that is friendly for Compose.
     */
    private suspend fun classifyWithAI(text: String): AIClassificationResult? = withContext(Dispatchers.IO) {
        try {
            val result = categoryClassifier.classifyTransaction(text)

            // Store the latest suggestion metadata for potential training recording
            suggestedCategoryId = result.categoryId
            classificationSource = result.source
            classificationConfidence = result.confidence

            // Notify user if fallback
            if (result.source == CategoryClassifierManager.ClassificationSource.FALLBACK) {
                withContext(Dispatchers.Main) {
                    val reason = result.reasoning ?: "Unknown error"
                    Toast.makeText(this@AddExpenseActivity, "⚠️ AI Check Failed: $reason", Toast.LENGTH_SHORT).show()
                }
            }

            AIClassificationResult(
                categoryId = result.categoryId,
                categoryName = result.categoryName,
                confidence = result.confidence,
                source = when (result.source) {
                    CategoryClassifierManager.ClassificationSource.TFLITE -> "tflite"
                    CategoryClassifierManager.ClassificationSource.GEMINI -> "gemini"
                    else -> "fallback"
                },
                isConfident = result.isConfident
            )
        } catch (e: Throwable) {
            android.util.Log.e("AddExpense", "Classification error (Throwable)", e)
            withContext(Dispatchers.Main) {
                Toast.makeText(this@AddExpenseActivity, "⚠️ AI Error: ${e.message ?: "Unknown"}", Toast.LENGTH_SHORT).show()
            }
            null
        }
    }

    /**
     * Save transaction and record classification metadata for training (if available).
     * Merged behavior: prefer recorded suggestedCategoryId & classification metadata from auto-classify
     * but fall back to finalCategoryId provided by the UI.
     */
    private fun saveTransaction(
        amount: Long,
        note: String,
        categoryId: String,
        isExpenseArg: Boolean,
        timestamp: Long,
        walletType: WalletType
    ) {
        // Determine final category for recording
        val finalCategoryIdForRecording = suggestedCategoryId ?: categoryId
        val finalCategoryName = if (finalCategoryIdForRecording == "balance_adjustment") {
            "Balance Adjustment"
        } else {
            CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == finalCategoryIdForRecording }?.name ?: "General"
        }

        // Record classification for training if description provided
        if (note.isNotBlank()) {
            lifecycleScope.launch {
                categoryClassifier.recordClassification(
                    inputText = note,
                    finalCategoryId = finalCategoryIdForRecording,
                    finalCategoryName = finalCategoryName,
                    suggestedCategoryId = suggestedCategoryId,
                    classificationSource = classificationSource,
                    confidence = classificationConfidence
                )
            }
        }



        // Save to Database
        lifecycleScope.launch(Dispatchers.IO) {
            val app = application as KachingApplication

            if (editingTransactionId != -1) {
                // EDIT MODE: Fetch existing transaction to preserve sync fields (remoteId, userId)
                val existingTransaction = app.repository.getById(editingTransactionId)
                if (existingTransaction != null) {
                    val updatedTransaction = existingTransaction.copy(
                        amount = amount,
                        content = if (note.isBlank()) finalCategoryName else note,
                        category = finalCategoryName,
                        timestamp = timestamp,
                        isExpense = isExpenseArg,
                        walletType = walletType,
                        updatedAt = System.currentTimeMillis()
                    )
                    app.repository.update(updatedTransaction)
                } else {
                    // Fallback: existing transaction not found, create new one
                    android.util.Log.w("AddExpense", "Existing transaction not found for edit, inserting as new")
                    val newTransaction = com.chulo.kaching.data.Transaction(
                        id = 0,
                        amount = amount,
                        content = if (note.isBlank()) finalCategoryName else note,
                        category = finalCategoryName,
                        timestamp = timestamp,
                        source = com.chulo.kaching.data.TransactionSource.MANUAL,
                        isExpense = isExpenseArg,
                        walletType = walletType
                    )
                    app.repository.insert(newTransaction)
                }
            } else {
                // NEW MODE: Create new transaction
                val transaction = com.chulo.kaching.data.Transaction(
                    id = 0,
                    amount = amount,
                    content = if (note.isBlank()) finalCategoryName else note,
                    category = finalCategoryName,
                    timestamp = timestamp,
                    source = com.chulo.kaching.data.TransactionSource.MANUAL,
                    isExpense = isExpenseArg,
                    walletType = walletType
                )
                app.repository.insert(transaction)
            }
        }

        if (editingTransactionId != -1) {
            Toast.makeText(this, "✨ Transaction updated!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "✨ Transaction saved!", Toast.LENGTH_SHORT).show()
        }
        finish()
    }

    /**
     * Called by Compose when description changes.
     * Auto-trigger removed as per user request.
     */
    private fun onDescriptionChanged(text: String) {
       // No-op
    }

    private fun onAutoClassifyToggle(enabled: Boolean, text: String) {
        // No-op
    }

    /**
     * Core auto-classify logic adapted from legacy activity.
     */
    private suspend fun triggerAutoClassify(text: String, allowGemini: Boolean) {
        try {
            // Classify using manager. The manager API may accept allowGemini flag -- if not, adapt accordingly.
            val result = categoryClassifier.classifyTransaction(text, allowGemini = allowGemini)

            // Store metadata
            suggestedCategoryId = result.categoryId
            classificationSource = result.source
            classificationConfidence = result.confidence

            // Update Compose-facing state
            classificationResultState.value = AIClassificationResult(
                categoryId = result.categoryId,
                categoryName = result.categoryName,
                confidence = result.confidence,
                source = when (result.source) {
                    CategoryClassifierManager.ClassificationSource.TFLITE -> "tflite"
                    CategoryClassifierManager.ClassificationSource.GEMINI -> "gemini"
                    else -> "fallback"
                },
                isConfident = result.isConfident
            )

            // If confident, push the selection to the Compose picker state so UI can select it
            if (result.isConfident) {
                val category = categoryClassifier.getCategoryById(result.categoryId)
                    ?: categoryClassifier.getUncategorizedCategory()
                // convert to compose item and set external selection
                val composeCategory = mapToComposeCategory(category)
                selectedCategoryFromPicker.value = composeCategory
            }

        } catch (e: Exception) {
            android.util.Log.e("AddExpense", "Auto-classify failed", e)
            withContext(Dispatchers.Main) {
                Toast.makeText(this@AddExpenseActivity, "❌ Lỗi phân loại: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /**
     * Show date picker (legacy behavior) — Compose should call this via onShowDatePicker lambda.
     */
    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate.set(year, month, dayOfMonth)
                // If you want Compose to reflect date change, add a callback parameter to AddExpenseScreen
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    override fun onDestroy() {
        super.onDestroy()
    }
}
