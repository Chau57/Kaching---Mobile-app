@file:OptIn(ExperimentalMaterial3Api::class)

package com.chulo.kaching.compose_demo

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import com.chulo.kaching.data.WalletType
import com.chulo.kaching.ui.screens.SmartAddScreen
import java.util.*

/**
 * Add Expense Screen
 * App Theme (Green) with English Interface
 */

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
    classificationResult: AIClassificationResult? = null,
    onDelete: (() -> Unit)? = null,
    onCurrentCategoryChanged: (CategoryItem) -> Unit = {},
    isPendingEdit: Boolean = false
) {
    var isExpense by remember { mutableStateOf(initialEditData?.isExpense ?: true) }
    var selectedWalletType by remember { mutableStateOf(initialEditData?.walletType ?: WalletType.CASH) }
    var amount by remember { mutableStateOf(initialEditData?.amount?.toString() ?: "0") }
    var note by remember { mutableStateOf(initialEditData?.note ?: "") }
    var isAmountFocused by remember { mutableStateOf(false) }

    // Smart Add Overlay State
    var showSmartAdd by remember { mutableStateOf(false) }
    var showDeleteConfirmation by remember { mutableStateOf(false) }

    if (showDeleteConfirmation) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmation = false },
            title = { Text("Delete Transaction?") },
            text = { Text("Are you sure you want to delete this transaction? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirmation = false
                        onDelete?.invoke()
                    }
                ) { Text("Delete", color = Color.Red) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmation = false }) { Text("Cancel") }
            }
        )
    }

    // Notify parent when note changes
    LaunchedEffect(note) {
        onDescriptionChanged(note)
    }
    
    val categories = if (isExpense) expenseCategories else incomeCategories
    
    // Default to first PRIORITY item, not just first category
    val allCategories = expenseCategories + incomeCategories + listOf(BalanceAdjustmentCategory)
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
    val focusManager = LocalFocusManager.current

    // Theme colors
    // Theme color based on type - use standard Expense red color
    val themeColor = if (isExpense) Expense else Income

    // Update category when switching tabs - but NOT on initial load in edit mode
    var hasUserSwitchedTab by remember { mutableStateOf(false) }
    LaunchedEffect(isExpense) {
        // Only reset category if user actively switched tabs, not on initial load
        if (hasUserSwitchedTab) {
            val defaultForTab = if (isExpense) {
                expenseCategories.find { it.id == "dining" } ?: expenseCategories.firstOrNull()
            } else {
                incomeCategories.find { it.id == "business" } ?: incomeCategories.firstOrNull()
            }
            selectedCategory = defaultForTab
            defaultForTab?.let { onCurrentCategoryChanged(it) }
        }
    }

    LaunchedEffect(externalSelectedCategory) {
        if (externalSelectedCategory != null) {
             // Avoid loop if already same
            if (selectedCategory?.id != externalSelectedCategory.id) {
                selectedCategory = externalSelectedCategory
            }
        }
    }

    // If Smart Add is showing, rendering it on top
    if (showSmartAdd) {
         SmartAddScreen(
             onClose = { showSmartAdd = false },
             onTransactionAdded = { content, amountVal ->
                  // Populate fields
                  note = content
                  amount = amountVal.toString()
                  showSmartAdd = false
             },
             shouldAutoSave = false // Integration Mode: Don't save, just return data
         )
         return // Early return to show only Smart Add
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
                    
                    if (isEditMode) {
                        IconButton(onClick = { showDeleteConfirmation = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = Color.Red
                            )
                        }
                    }
                    
                    // Smart Add Button (Only in Add Mode)
                    if (!isEditMode) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showSmartAdd = true },
                            color = Lavender,
                            contentColor = Color.White
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_sparkle),
                                    contentDescription = "Smart Add",
                                    modifier = Modifier.size(14.dp),
                                    tint = Color.White
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Smart Add",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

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
                        val amountValue = amount.replace(",", "").toLongOrNull() ?: 0L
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
                        containerColor = if (amount.isNotEmpty() && amount != "0") themeColor else Color(0xFFE0E0E0),
                        contentColor = if (amount.isNotEmpty() && amount != "0") Color.White else Color(0xFF9E9E9E)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp)
                ) {
                    Text(
                        text = if (isEditMode) {
                            if (isExpense) "Update Expense" else "Update Income"
                        } else {
                            if (isExpense) "Add Expense" else "Add Income"
                        },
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
                    val isBalanceAdjustment = selectedCategory?.id == "balance_adjustment"
                    
                    // Expense / Income toggle - Hidden for Balance Adjustment, Disabled in Edit Mode
                    if (!isBalanceAdjustment) {
                        TypeToggle(
                            isExpense = isExpense,
                            onTypeChange = { newValue ->
                                hasUserSwitchedTab = true
                                isExpense = newValue
                            },
                            // Enable toggle for new transactions and pending edits
                            isEnabled = !isEditMode || isPendingEdit
                        )
                    } else {
                        // Hidden as per user request (Nothing shown)
                    }
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Spacer(modifier = Modifier.height(20.dp))
                    
                    // Amount
                    Text(
                        "Amount",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                    
                    // Amount Logic
                    fun formatAmount(value: String): String {
                        if (value.isEmpty() || value == "0") return ""
                        val cleanString = value.filter { it.isDigit() }
                        return cleanString.toLongOrNull()?.let {
                            java.text.NumberFormat.getNumberInstance(Locale.GERMANY).format(it)
                        } ?: cleanString 
                    }
                    
                    OutlinedTextField(
                        value =  formatAmount(amount),
                        onValueChange = { input -> 
                            val clean = input.filter { it.isDigit() }
                            // Limit length to avoid overflow
                            if (clean.length <= 15) {
                                amount = if (clean.isEmpty()) "0" else clean
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focusState ->
                                isAmountFocused = focusState.isFocused
                            },
                        placeholder = {
                            Text("0", color = TextHint, fontSize = 28.sp, fontWeight = FontWeight.Bold) 
                        },
                        suffix = { Text("đ", color = themeColor, fontSize = 20.sp) },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                            }
                        ),
                        textStyle = LocalTextStyle.current.copy(
                            fontSize = 28.sp, 
                            fontWeight = FontWeight.Bold, 
                            color = themeColor
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = themeColor,
                            selectionColors = TextSelectionColors(
                                handleColor = themeColor,
                                backgroundColor = themeColor.copy(alpha = 0.3f)
                            )
                        ),
                        singleLine = true
                    )
                    
                    // Amount Suggestions - only show when amount field is focused
                    if (isAmountFocused && amount.isNotEmpty()) {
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
                                onCurrentCategoryChanged(targetCategory)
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

                    if (!isBalanceAdjustment) {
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
                            
                            // AI Classify (Auto Label + Manual Button)
                            if (isAIEnabled) {
                                Row(verticalAlignment = Alignment.CenterVertically) {

                                   
                                    OutlinedButton(
                                        onClick = {
                                            if (note.isBlank()) {
                                                android.widget.Toast.makeText(context, "Please enter a note to classify", android.widget.Toast.LENGTH_SHORT).show()
                                            } else {
                                                onRequestClassifyNow(note)
                                            }
                                        },
                                        modifier = Modifier.height(28.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        border = BorderStroke(1.dp, themeColor.copy(alpha = 0.5f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = Color.Transparent,
                                            contentColor = themeColor
                                        )
                                    ) {
                                        Text("Auto", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            Icons.Outlined.AutoAwesome,
                                            contentDescription = "AI Classify",
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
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
                        var overrideSlot1Category by remember { mutableStateOf<CategoryItem?>(null) }

                        // Initial sync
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
                        
                        // Sync when selectedCategory changes
                        LaunchedEffect(selectedCategory) {
                            if (selectedCategory != null) {
                                val p2 = priorityItems.getOrNull(1)
                                val p3 = priorityItems.getOrNull(2)
                                val visibleIds = listOfNotNull(p2?.id, p3?.id)
                                
                                // If selected is NOT visible in slots 2-3, it becomes the override for slot 1
                                if (!visibleIds.contains(selectedCategory!!.id)) {
                                    overrideSlot1Category = selectedCategory
                                }
                            }
                        }

                        val displayItems = remember(selectedCategory, isExpense, overrideSlot1Category) {
                            val items = ArrayList<CategoryItem>()
                            
                            val p1 = priorityItems.getOrNull(0)
                            val p2 = priorityItems.getOrNull(1)
                            val p3 = priorityItems.getOrNull(2)
                            
                            // Slot 1: Show Override if exists, else Priority 1
                            if (overrideSlot1Category != null) {
                                items.add(overrideSlot1Category!!)
                            } else {
                                if (p1 != null) items.add(p1)
                            }
                            
                            // Slot 2
                            if (p2 != null && p2.id != items.firstOrNull()?.id) items.add(p2)
                            
                            // Slot 3
                            if (p3 != null && p3.id != items.firstOrNull()?.id && p3.id != items.getOrNull(1)?.id) items.add(p3)
                            
                            // Slot 4: Always "Other"
                            items.add(CategoryItem("action_more", "Other", R.drawable.ic_cat_grid, color = Color.Gray))
                            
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
                                            onCurrentCategoryChanged(category)
                                        }
                                    }
                                )
                            }
                        }
                    } else {
                        // Display for Balance Adjustment (Read-only) -> HIDDEN as per user request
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
                            tint = themeColor, 
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}
