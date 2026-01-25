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
import com.chulo.kaching.logic.CategoryClassifierManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import androidx.compose.ui.graphics.Color

/**
 * Add Expense Activity - Jetpack Compose with CategoryPicker integration.
 */
class AddExpenseActivity : AppCompatActivity() {
    
    private var editingTransactionId = -1
    
    // State for selected category from bottom sheet
    private var selectedCategoryFromPicker = mutableStateOf<CategoryItem?>(null)
    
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
                timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis())
            )
        } else null
        
        setContent {
            val externalCategory by selectedCategoryFromPicker
            
            KachingComposeTheme {
                AddExpenseScreen(
                    onClose = { finish() },
                    onSave = { amount, note, categoryId, isExpense, timestamp ->
                        saveTransaction(amount, note, categoryId, isExpense, timestamp)
                    },
                    onShowCategoryPicker = { isExpense ->
                        showCategoryPicker(isExpense)
                    },
                    onClassifyRequest = { text ->
                        classifyWithAI(text)
                    },
                    isAIEnabled = categoryClassifier.isGeminiConfigured() || categoryClassifier.isTFLiteModelReady(),
                    initialEditData = editData,
                    externalSelectedCategory = externalCategory
                )
            }
        }
    }
    
    private fun showCategoryPicker(isExpense: Boolean) {
        val bottomSheet = CategoryPickerBottomSheet.newInstance(isExpense)
        bottomSheet.setOnCategorySelectedListener { category ->
            // Convert from CategoryGridAdapter.Category to Compose CategoryItem
            val composeCategory = mapToComposeCategory(category)
            selectedCategoryFromPicker.value = composeCategory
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
            Peach // Fallback
        }
        
        return CategoryItem(
            id = category.id,
            name = category.name,
            iconResId = iconResId,
            color = color
        )
    }
    
    private fun mapCategoryNameToId(categoryName: String): String {
        val category = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.name == categoryName }
        return category?.id ?: "general"
    }
    
    private suspend fun classifyWithAI(text: String): AIClassificationResult? = withContext(Dispatchers.IO) {
        try {
            val result = categoryClassifier.classifyTransaction(text)
            
            // Check for fallback/failure and notify user if needed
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
    
    private fun saveTransaction(
        amount: Long,
        note: String,
        categoryId: String,
        isExpense: Boolean,
        timestamp: Long
    ) {
        // Record classification for training
        if (note.isNotBlank()) {
            val categoryName = defaultCategories.find { it.id == categoryId }?.name ?: "General"
            lifecycleScope.launch {
                categoryClassifier.recordClassification(
                    inputText = note,
                    finalCategoryId = categoryId,
                    finalCategoryName = categoryName,
                    suggestedCategoryId = null,
                    classificationSource = CategoryClassifierManager.ClassificationSource.FALLBACK,
                    confidence = 0f
                )
            }
        }
        
        if (editingTransactionId != -1) {
            Toast.makeText(this, "✨ Transaction updated!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "✨ Transaction saved!", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
}
