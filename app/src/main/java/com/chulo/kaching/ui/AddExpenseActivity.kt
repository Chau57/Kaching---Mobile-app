package com.chulo.kaching.ui

import android.app.DatePickerDialog
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.R
import com.chulo.kaching.adapters.CategoryGridAdapter
import com.chulo.kaching.databinding.ActivityAddExpBinding
import com.chulo.kaching.logic.CategoryClassifierManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

/**
 * Add Expense Activity - Manual transaction input.
 * Features:
 * - Manual category selection
 * - Auto-classify category using AI (Gemini + TFLite)
 * - Label collection for on-device model training
 */
class AddExpenseActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityAddExpBinding
    private var selectedCategory: CategoryGridAdapter.Category? = CategoryGridAdapter.DEFAULT_CATEGORIES[0]
    private var selectedDate: Calendar = Calendar.getInstance()
    private var isExpense = true
    private val visibleCategories = mutableListOf<CategoryGridAdapter.Category>()
    
    private var editingTransactionId = -1 // Default -1 means Add Mode

    // Auto-classify state
    private var isAutoClassifyEnabled = false
    private var autoClassifyJob: Job? = null
    private var suggestedCategoryId: String? = null
    private var classificationSource: CategoryClassifierManager.ClassificationSource = CategoryClassifierManager.ClassificationSource.FALLBACK
    private var classificationConfidence: Float = 0f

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
        binding = ActivityAddExpBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        setupVisibleCategories()
        checkForEditMode() // Check extras before UI setup
        setupUI()
        setupClickListeners()
        setupAutoClassify()
    }
    
    private fun setupVisibleCategories() {
        val food = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == "food" }!!
        val shopping = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == "shopping" }!!
        val family = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == "family" }!!
        
        visibleCategories.add(food)
        visibleCategories.add(shopping)
        visibleCategories.add(family)
        
        bindCategoryToSlot(0, food)
        bindCategoryToSlot(1, shopping)
        bindCategoryToSlot(2, family)
    }

    private fun bindCategoryToSlot(index: Int, category: CategoryGridAdapter.Category) {
        when(index) {
            0 -> {
                binding.tvSlot1.text = category.name
                category.iconResId?.let { binding.ivSlot1.setImageResource(it) }
            }
            1 -> {
                binding.tvSlot2.text = category.name
                category.iconResId?.let { binding.ivSlot2.setImageResource(it) }
            }
            2 -> {
                binding.tvSlot3.text = category.name
                category.iconResId?.let { binding.ivSlot3.setImageResource(it) }
            }
        }
    }
    
    private fun checkForEditMode() {
        editingTransactionId = intent.getIntExtra(EXTRA_TRANSACTION_ID, -1)
        
        if (editingTransactionId != -1) {
            // Edit Mode: Read Extras
            val amount = intent.getLongExtra(EXTRA_AMOUNT, 0)
            val note = intent.getStringExtra(EXTRA_NOTE) ?: ""
            val categoryName = intent.getStringExtra(EXTRA_CATEGORY) ?: "General"
            val timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis())
            isExpense = intent.getBooleanExtra(EXTRA_IS_EXPENSE, true)
            
            // Populate Data
            binding.etAmount.setText(amount.toString())
            binding.etDescription.setText(note)
            selectedDate.timeInMillis = timestamp
            
            // Find Category
            val foundCategory = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.name == categoryName }
            if (foundCategory != null) {
                selectedCategory = foundCategory
            } else {
                 // Try mapping or default
                 selectedCategory = CategoryGridAdapter.DEFAULT_CATEGORIES.find { it.id == "general" }
            }
        }
    }
    
    private fun setupUI() {
        if (editingTransactionId != -1) {
            // Edit Mode UI
            binding.tvScreenTitle.text = "Edit Transaction"
            binding.btnSave.text = "Update Transaction"
        } else {
            binding.tvScreenTitle.text = "Add Transaction"
             binding.btnSave.text = "Add Transaction"
        }

        updateCategoryDisplay()
        updateDateDisplay()
        updateTransactionTypeUI()
    }
    
    private fun setupClickListeners() {
        binding.btnClose.setOnClickListener { finish() }
        
        // Slot 1
        binding.catSlot1.setOnClickListener {
            selectedCategory = visibleCategories[0]
            updateCategoryDisplay()
        }
        
        // Slot 2
        binding.catSlot2.setOnClickListener {
            selectedCategory = visibleCategories[1]
            updateCategoryDisplay()
        }

        // Slot 3
        binding.catSlot3.setOnClickListener {
            selectedCategory = visibleCategories[2]
            updateCategoryDisplay()
        }

        // Category picker
        binding.cardCategory.setOnClickListener {
            showCategoryPicker()
        }
        
        binding.cardDate.setOnClickListener { showDatePicker() }
        
        binding.btnExpense.setOnClickListener {
            isExpense = true
            updateTransactionTypeUI()
        }
        
        binding.btnIncome.setOnClickListener {
            isExpense = false
            updateTransactionTypeUI()
        }
        
        binding.btnSave.setOnClickListener { saveTransaction() }
    }
    
    private fun showCategoryPicker() {
        val bottomSheet = CategoryPickerBottomSheet.newInstance()
        bottomSheet.setOnCategorySelectedListener { category ->
            selectedCategory = category
            updateCategoryDisplay()
        }
        bottomSheet.show(supportFragmentManager, CategoryPickerBottomSheet.TAG)
    }
    
    private fun showDatePicker() {
        DatePickerDialog(
            this,
            { _, year, month, dayOfMonth ->
                selectedDate.set(year, month, dayOfMonth)
                updateDateDisplay()
            },
            selectedDate.get(Calendar.YEAR),
            selectedDate.get(Calendar.MONTH),
            selectedDate.get(Calendar.DAY_OF_MONTH)
        ).show()
    }
    
    private fun updateCategoryDisplay() {
        selectedCategory?.let { selected ->
            // Check if existing
            val existingIndex = visibleCategories.indexOfFirst { it.id == selected.id }
            
            if (existingIndex != -1) {
                // Exists -> Highlight it
                highlightSlot(existingIndex)
            } else {
                // New -> Replace slot 0
                visibleCategories[0] = selected
                bindCategoryToSlot(0, selected)
                highlightSlot(0)
            }
        }
    }
    
    private fun highlightSlot(index: Int) {
        val inactiveAlpha = 0.5f
        val activeAlpha = 1.0f
        
        // Reset all
        binding.catSlot1.alpha = inactiveAlpha
        binding.catSlot2.alpha = inactiveAlpha
        binding.catSlot3.alpha = inactiveAlpha
        binding.catSlot1.background.setTintList(null)
        binding.catSlot2.background.setTintList(null)
        binding.catSlot3.background.setTintList(null)
        
        // Highlight logic
        when(index) {
            0 -> {
                binding.catSlot1.alpha = activeAlpha
                binding.catSlot1.background.setTint(android.graphics.Color.parseColor("#FFF0F5")) // Lavender blush
            }
            1 -> {
                binding.catSlot2.alpha = activeAlpha
                binding.catSlot2.background.setTint(android.graphics.Color.parseColor("#FFF0F5"))
            }
            2 -> {
                binding.catSlot3.alpha = activeAlpha
                binding.catSlot3.background.setTint(android.graphics.Color.parseColor("#FFF0F5"))
            }
        }
    }
    
    private fun updateDateDisplay() {
        val today = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.US)
        
        val dateText = when {
            isSameDay(selectedDate, today) -> "Today, ${dateFormat.format(selectedDate.time)}"
            else -> dateFormat.format(selectedDate.time)
        }
        binding.tvDate.text = dateText
    }
    
    private fun updateTransactionTypeUI() {
        val context = binding.root.context
        if (isExpense) {
            // Expense Active
            binding.btnExpense.setBackgroundResource(com.chulo.kaching.R.drawable.bg_tab_selected)
            binding.btnExpense.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.coral_pink))
            binding.btnExpense.setTypeface(null, android.graphics.Typeface.BOLD)

            binding.btnIncome.setBackgroundResource(0) // Transparent
            binding.btnIncome.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.text_secondary))
            binding.btnIncome.setTypeface(null, android.graphics.Typeface.NORMAL)
            
            binding.btnSave.text = if(editingTransactionId != -1) "Update Transaction" else "Add Expense"
            binding.btnSave.backgroundTintList = androidx.core.content.ContextCompat.getColorStateList(context, com.chulo.kaching.R.color.coral_pink)
        } else {
            // Income Active
            binding.btnIncome.setBackgroundResource(com.chulo.kaching.R.drawable.bg_tab_selected)
            binding.btnIncome.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.mint)) // Use Mint for Income
            binding.btnIncome.setTypeface(null, android.graphics.Typeface.BOLD)

            binding.btnExpense.setBackgroundResource(0)
            binding.btnExpense.setTextColor(androidx.core.content.ContextCompat.getColor(context, com.chulo.kaching.R.color.text_secondary))
            binding.btnExpense.setTypeface(null, android.graphics.Typeface.NORMAL)
            
            binding.btnSave.text = if(editingTransactionId != -1) "Update Transaction" else "Add Income"
            binding.btnSave.backgroundTintList = androidx.core.content.ContextCompat.getColorStateList(context, com.chulo.kaching.R.color.mint) // Mint for Income
        }
    }
    
    private fun saveTransaction() {
        val amountText = binding.etAmount.text.toString()
        if (amountText.isEmpty()) {
            Toast.makeText(this, "Please enter an amount", Toast.LENGTH_SHORT).show()
            return
        }
        
        val amount = amountText.toLongOrNull()
        if (amount == null || amount <= 0) {
            Toast.makeText(this, "Invalid amount", Toast.LENGTH_SHORT).show()
            return
        }
        
        val description = binding.etDescription.text.toString().trim()

        // Record classification for training data
        if (description.isNotBlank() && selectedCategory != null) {
            lifecycleScope.launch {
                categoryClassifier.recordClassification(
                    inputText = description,
                    finalCategoryId = selectedCategory!!.id,
                    finalCategoryName = selectedCategory!!.name,
                    suggestedCategoryId = suggestedCategoryId,
                    classificationSource = classificationSource,
                    confidence = classificationConfidence
                )
            }
        }

        if (editingTransactionId != -1) {
            // Update Logic
            // TODO: Call ViewModel to update
             Toast.makeText(this, "✨ Transaction updated!", Toast.LENGTH_SHORT).show()
        } else {
            // Add Logic
             Toast.makeText(this, "✨ Transaction saved!", Toast.LENGTH_SHORT).show()
        }
        finish()
    }
    
    /**
     * Sets up auto-classify feature.
     */
    private fun setupAutoClassify() {
        // Check if Gemini is configured
        val isConfigured = categoryClassifier.isGeminiConfigured()
        val isTFLiteReady = categoryClassifier.isTFLiteModelReady()

        android.util.Log.d("AddExpense", "Auto-classify setup: Gemini=$isConfigured, TFLite=$isTFLiteReady")

        // Update status text
        binding.tvAutoClassifyStatus.text = when {
            isTFLiteReady -> "🚀 On-device model ready (fast & offline)"
            isConfigured -> "☁️ AI cloud classification enabled"
            else -> "⚠️ API key chưa được cấu hình"
        }

        // Initially hide classify result section
        binding.layoutClassifyResult.visibility = View.GONE
        binding.layoutConfidence.visibility = View.GONE

        // Setup switch listener
        binding.switchAutoClassify.setOnCheckedChangeListener { _, isChecked ->
            isAutoClassifyEnabled = isChecked
            binding.layoutClassifyResult.visibility = if (isChecked) View.VISIBLE else View.GONE

            if (isChecked) {
                // Trigger classification if there's already text
                val text = binding.etDescription.text.toString()
                if (text.length >= 3) {
                    triggerAutoClassify(text, allowGemini = false)
                }
            } else {
                // Reset classification state
                resetClassificationState()
            }
        }

        // Setup classify now button
        binding.btnClassifyNow.setOnClickListener {
            val text = binding.etDescription.text.toString()
            if (text.isNotBlank()) {
                triggerAutoClassify(text, allowGemini = true)
            } else {
                Toast.makeText(this, "Vui lòng nhập mô tả trước", Toast.LENGTH_SHORT).show()
            }
        }

        // Setup text watcher for auto-classify on typing
        binding.etDescription.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}

            override fun afterTextChanged(s: Editable?) {
                if (isAutoClassifyEnabled && s != null && s.length >= 3) {
                    // Debounce: Wait 500ms after user stops typing
                    autoClassifyJob?.cancel()
                    autoClassifyJob = lifecycleScope.launch {
                        delay(500)
                        // Typing only triggers offline models (TFLite/Rules)
                        triggerAutoClassify(s.toString(), allowGemini = false)
                    }
                }
            }
        })
    }

    /**
     * Triggers auto-classification.
     * @param allowGemini Whether to allow calling online Gemini API
     */
    private fun triggerAutoClassify(text: String, allowGemini: Boolean) {
        autoClassifyJob?.cancel()
        autoClassifyJob = lifecycleScope.launch {
            showClassifyLoading(true)
            android.util.Log.d("AddExpense", "Starting auto-classify for: '$text' (allowGemini=$allowGemini)")

            try {
                // Pass allowGemini to manager
                val result = categoryClassifier.classifyTransaction(text, allowGemini = allowGemini)
                android.util.Log.d("AddExpense", "Classification result: ${result.categoryId}, confidence=${result.confidence}, source=${result.source}")

                // Store classification metadata
                suggestedCategoryId = result.categoryId
                classificationSource = result.source
                classificationConfidence = result.confidence

                // Update UI
                showClassificationResult(result)

                // Auto-select category if confident
                if (result.isConfident) {
                    val category = categoryClassifier.getCategoryById(result.categoryId)
                        ?: categoryClassifier.getUncategorizedCategory()
                    selectedCategory = category
                    updateCategoryDisplay()
                    android.util.Log.d("AddExpense", "Auto-selected category: ${category.name}")
                }
            } catch (e: Exception) {
                android.util.Log.e("AddExpense", "Classification error", e)
                binding.tvClassifyResult.text = "❌ Lỗi phân loại: ${e.message}"
            } finally {
                showClassifyLoading(false)
            }
        }
    }

    /**
     * Shows loading state for classification.
     */
    private fun showClassifyLoading(isLoading: Boolean) {
        binding.progressClassify.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnClassifyNow.visibility = if (isLoading) View.GONE else View.VISIBLE
        binding.tvClassifyResult.visibility = if (isLoading) View.GONE else View.VISIBLE
    }

    /**
     * Shows classification result.
     */
    private fun showClassificationResult(result: CategoryClassifierManager.ClassificationResult) {
        val sourceEmoji = when (result.source) {
            CategoryClassifierManager.ClassificationSource.RULES -> "⚡"
            CategoryClassifierManager.ClassificationSource.TFLITE -> "📱"
            CategoryClassifierManager.ClassificationSource.GEMINI -> "☁️"
            CategoryClassifierManager.ClassificationSource.FALLBACK -> "❓"
        }

        val confidencePercent = (result.confidence * 100).toInt()

        if (result.isConfident) {
            binding.tvClassifyResult.text = "$sourceEmoji ${result.categoryName}"
            binding.tvClassifyResult.setTextColor(ContextCompat.getColor(this, R.color.mint))
        } else {
            binding.tvClassifyResult.text = "$sourceEmoji ${result.categoryName}"
            binding.tvClassifyResult.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }

        // Show confidence
        binding.layoutConfidence.visibility = View.VISIBLE
        binding.tvConfidence.text = "Confidence: $confidencePercent%"

        // Update confidence indicator color
        val indicatorColor = when {
            result.confidence >= 0.8f -> ContextCompat.getColor(this, R.color.mint) // Green
            result.confidence >= 0.5f -> ContextCompat.getColor(this, android.R.color.holo_orange_light) // Orange
            else -> ContextCompat.getColor(this, android.R.color.holo_red_light) // Red
        }
        binding.confidenceIndicator.background.setTint(indicatorColor)
    }

    /**
     * Resets classification state.
     */
    private fun resetClassificationState() {
        suggestedCategoryId = null
        classificationSource = CategoryClassifierManager.ClassificationSource.FALLBACK
        classificationConfidence = 0f
        binding.layoutConfidence.visibility = View.GONE
        binding.tvClassifyResult.text = ""
    }

    private fun isSameDay(cal1: Calendar, cal2: Calendar): Boolean {
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
               cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }
}
