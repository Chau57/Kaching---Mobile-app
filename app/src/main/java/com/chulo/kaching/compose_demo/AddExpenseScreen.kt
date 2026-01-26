@file:OptIn(ExperimentalMaterial3Api::class)

package com.chulo.kaching.compose_demo

import android.app.DatePickerDialog
import android.content.Context
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import com.chulo.kaching.R
import com.chulo.kaching.data.WalletType
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

/**
 * Add Expense Screen
 * App Theme (Green) with English Interface
 */

// Use App Colors from Color.kt
// Primary = Green
// Income = Green
// Expense = Red

data class CategoryItem(
    val id: String,
    val name: String,
    val iconResId: Int,
    val color: Color = Color.LightGray
)

// ========== EXPENSE CATEGORIES ==========
// Group 1: Daily
val dailyExpenseCategories = listOf(
    CategoryItem("supermarket", "Supermarket", R.drawable.ic_cat_supermarket, Color(0xFFFF7043)),
    CategoryItem("dining", "Dining", R.drawable.ic_cat_dining, Color(0xFF4CAF50)),
    CategoryItem("transport", "Transport", R.drawable.ic_cat_car, Color(0xFF42A5F5)),
)

// Group 2: Incidental
val incidentalCategories = listOf(
    CategoryItem("education", "Education", R.drawable.ic_cat_graduation, Color(0xFF5C6BC0)),
    CategoryItem("shopping", "Shopping", R.drawable.ic_cat_bag, Color(0xFFEC407A)),
    CategoryItem("entertainment", "Entertainment", R.drawable.ic_cat_movie, Color(0xFFAB47BC)),
    CategoryItem("beauty", "Beauty", R.drawable.ic_cat_beautify, Color(0xFFF48FB1)),
    CategoryItem("health", "Health", R.drawable.ic_cat_heart, Color(0xFFEF5350)),
    CategoryItem("charity", "Charity", R.drawable.ic_cat_charity, Color(0xFF26A69A)),
)

// Group 3: Fixed
val fixedCategories = listOf(
    CategoryItem("bills", "Bills", R.drawable.ic_cat_receipt, Color(0xFF78909C)),
    CategoryItem("housing", "Housing", R.drawable.ic_cat_house, Color(0xFF8D6E63)),
    CategoryItem("family", "Family", R.drawable.ic_cat_people, Color(0xFFFF8A65)),
)

// Group 4: Investment
val investmentCategories = listOf(
    CategoryItem("invest", "Invest", R.drawable.ic_cat_invest, Color(0xFF66BB6A)),
    CategoryItem("study", "Study", R.drawable.ic_cat_book, Color(0xFF29B6F6)),
)

// All expense categories
val expenseCategories = dailyExpenseCategories + incidentalCategories + fixedCategories + 
    listOf(
        CategoryItem("undefined", "Undefined", R.drawable.ic_cat_undefined, Color(0xFF9E9E9E)),
        CategoryItem("other", "Other", R.drawable.ic_cat_grid, Color(0xFF90A4AE))
    )

// ========== INCOME CATEGORIES ==========
val incomeCategories = listOf(
    CategoryItem("debt_collect", "Debt", R.drawable.ic_cat_debt, Color(0xFFF48FB1)),
    CategoryItem("business", "Business", R.drawable.ic_cat_chart, Color(0xFF4CAF50)),
    CategoryItem("profit", "Profit", R.drawable.ic_cat_profit, Color(0xFF66BB6A)),
    CategoryItem("bonus", "Bonus", R.drawable.ic_cat_bonus, Color(0xFFFFD54F)),
    CategoryItem("subsidy", "Subsidy", R.drawable.ic_cat_subsidy, Color(0xFF4DB6AC)),
    CategoryItem("salary", "Salary", R.drawable.ic_cat_salary, Color(0xFF9575CD)),
    CategoryItem("undefined", "Undefined", R.drawable.ic_cat_undefined, Color(0xFF9E9E9E)),
    CategoryItem("other", "Other", R.drawable.ic_cat_grid, Color(0xFF90A4AE)),
)

data class EditTransactionData(
    val id: Long = 0,
    val amount: Long = 0,
    val note: String = "",
    val categoryId: String = "food",
    val isExpense: Boolean = true,
    val timestamp: Long = System.currentTimeMillis(),
    val walletType: WalletType = WalletType.CASH
)

data class AIClassificationResult(
    val category: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val confidence: Float = 0f,
    val source: String = "",
    val isConfident: Boolean = false
)

@Preview(showBackground = true)
@Composable
fun AddExpenseScreenPreview() {
    KachingComposeTheme {
        AddExpenseScreen(
            onClose = {},
            onSave = { _, _, _, _, _, _ -> },
            onShowCategoryPicker = {}
        )
    }
}

@Composable
fun AddExpenseScreen(
    onClose: () -> Unit,
    onSave: (amount: Long, note: String, category: String, isExpense: Boolean, timestamp: Long, walletType: WalletType) -> Unit,
    onShowCategoryPicker: (Boolean) -> Unit,
    onAutoClassifyToggle: (Boolean, String) -> Unit = { _, _ -> },
    onDescriptionChanged: (String) -> Unit = {},
    onRequestClassifyNow: (String) -> Unit = {},
    isAIEnabled: Boolean = true,
    initialEditData: EditTransactionData? = null,
    externalSelectedCategory: CategoryItem? = null,
    classificationResult: AIClassificationResult? = null
) {
    var isExpense by remember { mutableStateOf(initialEditData?.isExpense ?: true) }
    var selectedWalletType by remember { mutableStateOf(initialEditData?.walletType ?: WalletType.CASH) }
    var amount by remember { mutableStateOf(initialEditData?.amount?.toString() ?: "") }
    var note by remember { mutableStateOf(initialEditData?.note ?: "") }
    
    // Notify parent when note changes
    LaunchedEffect(note) {
        onDescriptionChanged(note)
    }
    
    val categories = if (isExpense) expenseCategories else incomeCategories
    
    // Default to first PRIORITY item, not just first category
    // FIX: Check initialEditData first!
    val allCategories = expenseCategories + incomeCategories
    val initialCategory = if (initialEditData != null) {
        allCategories.find { it.id == initialEditData.categoryId }
    } else null

    val defaultCategory = initialCategory ?: if (isExpense) {
        expenseCategories.find { it.id == "dining" } ?: expenseCategories.firstOrNull()
    } else {
        incomeCategories.find { it.id == "business" } ?: incomeCategories.firstOrNull()
    }
    var selectedCategory by remember { mutableStateOf<CategoryItem?>(defaultCategory) }
    var selectedDate by remember { mutableStateOf(initialEditData?.timestamp ?: System.currentTimeMillis()) }
    
    val scrollState = rememberScrollState()
    val isEditMode = initialEditData != null
    val context = LocalContext.current
    
    // Theme colors
    val ExpensePink = Color(0xFFE91E63) // Pink for Expense
    val IncomeGreen = Color(0xFF4CAF50) // Green for Income
    val themeColor = if (isExpense) ExpensePink else IncomeGreen
    
    // Update category when switching tabs - but NOT on initial load in edit mode
    var hasUserSwitchedTab by remember { mutableStateOf(false) }
    LaunchedEffect(isExpense) {
        // Only reset category if user actively switched tabs, not on initial load
        if (hasUserSwitchedTab) {
            selectedCategory = if (isExpense) {
                expenseCategories.find { it.id == "dining" } ?: expenseCategories.firstOrNull()
            } else {
                incomeCategories.find { it.id == "business" } ?: incomeCategories.firstOrNull()
            }
        }
    }

    LaunchedEffect(externalSelectedCategory) {
        if (externalSelectedCategory != null) {
            selectedCategory = externalSelectedCategory
        }
    }

    Scaffold(
        topBar = {
            // App Standard Header (Green)
            Surface(
                color = Color.White, // White background
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = TextPrimary)
                    }
                    Text(
                        text = if (isEditMode) "Edit Transaction" else "Add Transaction",
                        modifier = Modifier.weight(1f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                    Icon(Icons.Default.CameraAlt, contentDescription = "Scan", tint = Color.Transparent) // Hidden or Removed
                }
            }
        },
        bottomBar = {
            // Bottom button
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.Transparent, // Transparent background
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Button(
                    onClick = {
                        val amountValue = amount.toLongOrNull() ?: 0L
                        if (amountValue > 0 && selectedCategory != null) {
                            onSave(amountValue, note, selectedCategory!!.id, isExpense, selectedDate, selectedWalletType)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(26.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (amount.isNotEmpty()) themeColor else Color(0xFFE0E0E0),
                        contentColor = if (amount.isNotEmpty()) Color.White else Color(0xFF9E9E9E)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text(
                        text = if (isExpense) "Add Expense" else "Add Income",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp
                    )
                }
            }
        },
        containerColor = Color(0xFFF5F5F5) // Standard light gray background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(scrollState)
        ) {
            // Tab selector removed as requested (Manual only)
            Spacer(modifier = Modifier.height(16.dp))
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Main form card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(16.dp),
                // Card Background
                colors = CardDefaults.cardColors(containerColor = if (isExpense) Color(0xFFFFF8FA) else Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Expense / Income toggle
                    TypeToggle(isExpense = isExpense, onTypeChange = { newValue ->
                        hasUserSwitchedTab = true
                        isExpense = newValue
                    })
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Wallet Selector moved to bottom
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Amount
                    Text(
                        "Amount",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    
                    // Amount Logic
                    fun formatAmount(value: String): String {
                        if (value.isEmpty()) return ""
                        // Remove existing non-digits to clean
                        val cleanString = value.filter { it.isDigit() }
                        // Parse and format
                        return cleanString.toLongOrNull()?.let {
                            java.text.NumberFormat.getNumberInstance(Locale.GERMANY).format(it)
                        } ?: cleanString // Fallback or empty
                    }
                    
                    OutlinedTextField(
                        value =  formatAmount(amount),
                        onValueChange = { input -> 
                            val clean = input.filter { it.isDigit() }
                            // Limit length to avoid overflow
                            if (clean.length <= 15) {
                                amount = clean
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { 
                            Text("0", color = TextHint, fontSize = 28.sp, fontWeight = FontWeight.Bold) 
                        },
                        suffix = { Text("đ", color = themeColor, fontSize = 20.sp) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 28.sp, 
                            fontWeight = FontWeight.Bold, 
                            color = themeColor
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                    
                    // Amount Suggestions
                    if (amount.isNotEmpty()) {
                         val currentVal = amount.toLongOrNull() ?: 0L
                         if (currentVal > 0) {
                             val suggestions = if (currentVal < 1000) {
                                 listOf(currentVal * 1000, currentVal * 10000, currentVal * 100000)
                             } else {
                                 listOf(currentVal * 10, currentVal * 100, currentVal * 1000)
                             }
                             
                             // Filter out values >= 1 billion
                             val validSuggestions = suggestions.filter { it < 1_000_000_000L }
                             
                             if (validSuggestions.isNotEmpty()) {
                                 Row(
                                     modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                     horizontalArrangement = Arrangement.spacedBy(8.dp)
                                 ) {
                                     validSuggestions.forEach { sugg ->
                                         SuggestionChip(
                                             onClick = { amount = sugg.toString() },
                                             label = { Text(formatAmount(sugg.toString())) },
                                             colors = SuggestionChipDefaults.suggestionChipColors(
                                                 containerColor = Color.White,
                                                 labelColor = themeColor
                                             ),
                                             border = BorderStroke(1.dp, themeColor.copy(alpha=0.5f))
                                         )
                                     }
                                 }
                                 Spacer(modifier = Modifier.height(8.dp))
                             }
                         }
                    }
                    
                    Divider(color = Color(0xFFEEEEEE))
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Note (moved above Category for AI classification)
                    Text("Note", color = TextSecondary, fontSize = 13.sp)

                    Spacer(modifier = Modifier.height(8.dp))
                    
                    // AI Classification Logic
                    // Observe external classification result
                    LaunchedEffect(classificationResult) {
                         classificationResult?.let { result ->
                             // Prepare list of all available categories including "undefined"
                            val allCats = expenseCategories + incomeCategories
                            
                            // Logic: Use result ID, or fallback to "undefined"
                            var targetCategory: CategoryItem? = null
                            
                            if (result.categoryId.isNotEmpty()) {
                                targetCategory = allCats.find { it.id == result.categoryId }
                            }
                            
                            // If not found, try finding "undefined"
                            if (targetCategory == null) {
                                targetCategory = allCats.find { it.id == "undefined" }
                            }
                            
                            if (targetCategory != null) {
                                // Context switch logic
                                val isCatExpense = expenseCategories.any { it.id == targetCategory.id }
                                if (targetCategory.id != "undefined") {
                                    if (isCatExpense != isExpense) {
                                        isExpense = isCatExpense
                                    }
                                }
                                selectedCategory = targetCategory
                            }
                         }
                    }
                    
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { 
                            Text("Describe transaction (e.g. 'Lunch 30k')", color = TextHint, fontSize = 14.sp) 
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent
                        ),
                        singleLine = true
                    )
                    
                    Divider(color = Color(0xFFEEEEEE))
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Category Header with AI Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Category", color = TextSecondary, fontSize = 13.sp)
                            Text("*", color = themeColor, fontSize = 13.sp)
                        }
                        
                        // AI Classify Button (Visible if AI Enabled)
                        // AI Classify Button (Visible if AI Enabled)
                        if (isAIEnabled) {
                            IconButton(
                                onClick = {
                                    if (note.isBlank()) {
                                        android.widget.Toast.makeText(context, "Please enter a note to classify", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        onRequestClassifyNow(note)
                                    }
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.AutoAwesome,
                                    contentDescription = "AI Classify",
                                    tint = TextSecondary, // SImpler gray color
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))

                    // Simplified Category List (MoMo Style)
                    val priorityIds = if (isExpense) 
                        listOf("dining", "shopping", "family") 
                    else 
                        listOf("business", "salary", "bonus")
                        
                    val priorityItems = priorityIds.mapNotNull { id -> categories.find { it.id == id } }
                    
                    // State to hold the override category for Slot 1
                    // Logic: If selected category is not displayed in slots 2-3, show it at slot 1
                    var overrideSlot1Category by remember { mutableStateOf<CategoryItem?>(null) }

                    // Initial sync: If we opened in Edit Mode with a category that won't be visible in slots 2-3
                    LaunchedEffect(initialEditData) {
                         if (initialEditData != null && selectedCategory != null) {
                             val p2 = priorityItems.getOrNull(1)
                             val p3 = priorityItems.getOrNull(2)
                             val visibleIds = listOfNotNull(p2?.id, p3?.id)
                             if (!visibleIds.contains(selectedCategory!!.id)) {
                                 overrideSlot1Category = selectedCategory
                             }
                         }
                    }
                    
                    // Sync when selectedCategory changes - show at slot 1 if not visible in slots 2-3
                    LaunchedEffect(selectedCategory) {
                        if (selectedCategory != null) {
                            val p2 = priorityItems.getOrNull(1)
                            val p3 = priorityItems.getOrNull(2)
                            val visibleIds = listOfNotNull(p2?.id, p3?.id)
                            
                            // If selected is NOT visible in slots 2-3, it becomes the override for slot 1
                            if (!visibleIds.contains(selectedCategory!!.id)) {
                                overrideSlot1Category = selectedCategory
                            }
                            // If selected IS visible in slots 2-3, no need to override slot 1
                            // Keep existing override (don't clear it)
                        }
                    }

                    val displayItems = remember(selectedCategory, isExpense, overrideSlot1Category) {
                        val items = ArrayList<CategoryItem>()
                        
                        // Parse priorities safely
                        val p1 = priorityItems.getOrNull(0)
                        val p2 = priorityItems.getOrNull(1)
                        val p3 = priorityItems.getOrNull(2)
                        
                        // Slot 1: Show Override if exists, else Priority 1
                        if (overrideSlot1Category != null) {
                            items.add(overrideSlot1Category!!)
                        } else {
                            if (p1 != null) items.add(p1)
                        }
                        
                        // Slot 2: Always Priority 2 (if exists) AND if different from Slot 1 (for robustness)
                        if (p2 != null && p2.id != items.firstOrNull()?.id) items.add(p2)
                        
                        // Slot 3: Always Priority 3 (if exists) AND if diff
                        if (p3 != null && p3.id != items.firstOrNull()?.id && p3.id != items.getOrNull(1)?.id) items.add(p3)
                        
                        // Slot 4: Always "Other"
                        items.add(CategoryItem("action_more", "Other", R.drawable.ic_cat_grid, Color.Gray))
                        
                        items
                    }
                    
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        displayItems.forEach { category ->
                            val isActionMore = category.id == "action_more"
                            
                            CategoryItemView(
                                category = category,
                                isSelected = selectedCategory?.id == category.id,
                                themeColor = themeColor,
                                modifier = Modifier.weight(1f),
                                onClick = { 
                                    if (isActionMore) {
                                        onShowCategoryPicker(isExpense)
                                    } else {
                                        selectedCategory = category
                                    }
                                }
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(20.dp))

                    // Wallet Source (Menu Style)
                    WalletSelectorMenu(
                        selectedWallet = selectedWalletType,
                        onWalletSelected = { selectedWalletType = it }
                    )
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Date
                    Row {
                        Text("Date", color = TextSecondary, fontSize = 13.sp)
                        Text("*", color = themeColor, fontSize = 13.sp)
                    }
                    
                    Spacer(modifier = Modifier.height(8.dp))

                    // Date Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                showDatePicker(context, selectedDate, isExpense) { newDate ->
                                    selectedDate = newDate
                                }
                            }
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            formatDate(selectedDate),
                            color = TextPrimary, // Revert to Black
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            Icons.Default.CalendarToday,
                            contentDescription = "Pick date",
                            tint = themeColor, // Keep Icon colored? User said "màu của ngày để màu đen", "đổi màu của lịch hiển thị".
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    

                }
            }
            
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
fun TypeToggle(isExpense: Boolean, onTypeChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF5F5F5))
            .padding(4.dp)
    ) {
        // Expense Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isExpense) Expense else Color.Transparent)
                .clickable { onTypeChange(true) }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Expense",
                    color = if (isExpense) Color.White else TextSecondary,
                    fontWeight = if (isExpense) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }
        
        // Income Tab
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (!isExpense) Income else Color.Transparent)
                .clickable { onTypeChange(false) }
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Income",
                    color = if (!isExpense) Color.White else TextSecondary,
                    fontWeight = if (!isExpense) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun CategoryItemView(
    category: CategoryItem,
    isSelected: Boolean,
    themeColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .aspectRatio(1f) // Square shape
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) themeColor else Color(0xFFEEEEEE),
                shape = RoundedCornerShape(12.dp)
            )
            .background(if (isSelected) themeColor.copy(alpha = 0.1f) else Color.White)
            .clickable { onClick() }
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // No bubble background, just Icon
        Icon(
            painter = painterResource(id = category.iconResId),
            contentDescription = category.name,
            tint = category.color,
            modifier = Modifier.size(32.dp) // Larger icon since bubble is gone
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        Text(
            category.name,
            fontSize = 11.sp,
            color = TextPrimary,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            textAlign = TextAlign.Center,
            minLines = 2,
            maxLines = 3, // Allow more lines for full text
            lineHeight = 13.sp,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
    }
}

fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("'Today, 'dd/MM/yyyy", Locale.US)
    val today = Calendar.getInstance()
    val date = Calendar.getInstance().apply { timeInMillis = timestamp }
    
    return if (today.get(Calendar.DAY_OF_YEAR) == date.get(Calendar.DAY_OF_YEAR) &&
               today.get(Calendar.YEAR) == date.get(Calendar.YEAR)) {
        sdf.format(Date(timestamp))
    } else {
        SimpleDateFormat("dd/MM/yyyy", Locale.US).format(Date(timestamp))
    }
}

fun showDatePicker(context: Context, currentDate: Long, isExpense: Boolean = true, onDateSelected: (Long) -> Unit) {
    val calendar = Calendar.getInstance().apply { timeInMillis = currentDate }
    val themeResId = if (isExpense) R.style.ThemeOverlay_App_DatePicker_Expense else R.style.ThemeOverlay_App_DatePicker_Income
    
    DatePickerDialog(
        context,
        themeResId,
        { _, year, month, dayOfMonth ->
            val newCalendar = Calendar.getInstance().apply {
                set(year, month, dayOfMonth)
            }
            onDateSelected(newCalendar.timeInMillis)
        },
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH),
        calendar.get(Calendar.DAY_OF_MONTH)
    ).show()
}

// Keep old constant name for compatibility
val defaultCategories = expenseCategories

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletSelectorMenu(
    selectedWallet: WalletType,
    onWalletSelected: (WalletType) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val iconRes = if (selectedWallet == WalletType.DIGITAL) R.drawable.ic_digital else R.drawable.ic_cash
    val label = if (selectedWallet == WalletType.DIGITAL) "Digital Wallet" else "Cash Wallet"
    val color = if (selectedWallet == WalletType.DIGITAL) Color(0xFF4CAF50) else Color(0xFFFFB300)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor() // Ensures menu attaches here
                .clip(RoundedCornerShape(8.dp))
                .clickable { expanded = true }
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Wallet", color = TextSecondary, fontSize = 13.sp)
            Spacer(modifier = Modifier.weight(1f))
            
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                color = TextPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.width(4.dp))
            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
        }

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color.White)
        ) {
            DropdownMenuItem(
                text = { Text("Cash Wallet") },
                onClick = { 
                    onWalletSelected(WalletType.CASH)
                    expanded = false
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_cash),
                        contentDescription = null,
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
            DropdownMenuItem(
                text = { Text("Digital Wallet") },
                onClick = { 
                    onWalletSelected(WalletType.DIGITAL)
                    expanded = false
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_digital),
                        contentDescription = null,
                        tint = Color(0xFF4CAF50),
                        modifier = Modifier.size(20.dp)
                    )
                }
            )
        }
    }
}
