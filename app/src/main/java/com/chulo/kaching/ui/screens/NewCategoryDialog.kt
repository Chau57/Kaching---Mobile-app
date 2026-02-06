@file:OptIn(ExperimentalMaterial3Api::class)

package com.chulo.kaching.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.chulo.kaching.compose_demo.TextPrimary
import com.chulo.kaching.compose_demo.TextSecondary
import com.chulo.kaching.data.CustomCategory
import java.util.UUID

/**
 * Emoji icons for custom category selection
 */
val emojiIcons = listOf(
    "☕", "🍕", "🍔", "🍜", "🍣", "🍰",
    "🚗", "🚌", "✈️", "🚲", "⛽", "🚕",
    "🏠", "🏢", "🏥", "🏫", "🏪", "🏨",
    "💼", "📱", "💻", "🎮", "📚", "🎬",
    "👔", "👗", "👟", "💄", "💍", "🎁",
    "💪", "🏃", "🧘", "⚽", "🎾", "🏊",
    "🐕", "🐈", "🐟", "🌸", "🌳", "🎄",
    "✨", "💫", "🌟", "❤️", "💝", "🎉",
)

/**
 * Parent expense groups
 */
enum class ExpenseGroup(val id: String, val displayName: String) {
    DAILY("daily", "Daily"),
    INCIDENTAL("incidental", "Incidental"),
    FIXED("fixed", "Fixed"),
    INVESTMENT("investment", "Investment")
}

/**
 * Dialog for creating a new custom category
 */
@Composable
fun NewCategoryDialog(
    onDismiss: () -> Unit,
    onSave: (CustomCategory) -> Unit,
    initialIsExpense: Boolean = true
) {
    var name by remember { mutableStateOf("") }
    var selectedEmoji by remember { mutableStateOf(emojiIcons.first()) }
    var isExpense by remember { mutableStateOf(initialIsExpense) }
    var selectedGroup by remember { mutableStateOf(ExpenseGroup.DAILY) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
            ) {
                // Header
                DialogHeader(onClose = onDismiss)

                // Scrollable Content
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .background(Color.White)
                        .padding(horizontal = 20.dp)
                ) {
                    Spacer(modifier = Modifier.height(16.dp))

                    // Category Name Input
                    SectionLabel("Category Name")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("e.g. Coffee, Gym, Pets...", color = Color.Gray) },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF5C6BC0),
                            unfocusedBorderColor = Color(0xFFE0E0E0),
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Type Toggle (Expense / Income) - Improved design
                    SectionLabel("Type")
                    Spacer(modifier = Modifier.height(10.dp))
                    TypeToggleButtons(
                        isExpense = isExpense,
                        onTypeChange = { isExpense = it }
                    )

                    // Parent Group (only for Expense)
                    if (isExpense) {
                        Spacer(modifier = Modifier.height(20.dp))
                        SectionLabel("Group")
                        Spacer(modifier = Modifier.height(10.dp))
                        GroupSelector(
                            selectedGroup = selectedGroup,
                            onGroupSelected = { selectedGroup = it }
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Emoji Icon Selection
                    SectionLabel("Icon")
                    Spacer(modifier = Modifier.height(10.dp))
                    EmojiGrid(
                        selectedEmoji = selectedEmoji,
                        onEmojiSelected = { selectedEmoji = it }
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // Save Button
                SaveButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        val category = CustomCategory(
                            id = UUID.randomUUID().toString(),
                            name = name.trim(),
                            iconResId = 0,
                            iconEmoji = selectedEmoji,
                            isExpense = isExpense,
                            parentGroup = if (isExpense) selectedGroup.id else null,
                            colorHex = "#9E9E9E"
                        )
                        onSave(category)
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 14.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary
    )
}

@Composable
private fun DialogHeader(onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "New Category",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        IconButton(
            onClick = onClose,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = TextSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)
}

@Composable
private fun TypeToggleButtons(
    isExpense: Boolean,
    onTypeChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF5F5F5))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Expense Button
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isExpense) Color.White else Color.Transparent)
                .clickable { onTypeChange(true) }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "💸",
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Expense",
                    fontSize = 14.sp,
                    fontWeight = if (isExpense) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isExpense) Color(0xFFE53935) else TextSecondary
                )
            }
        }

        // Income Button
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(if (!isExpense) Color.White else Color.Transparent)
                .clickable { onTypeChange(false) }
                .padding(vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "💰",
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Income",
                    fontSize = 14.sp,
                    fontWeight = if (!isExpense) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (!isExpense) Color(0xFF43A047) else TextSecondary
                )
            }
        }
    }
}

@Composable
private fun GroupSelector(
    selectedGroup: ExpenseGroup,
    onGroupSelected: (ExpenseGroup) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Row 1: Daily, Incidental
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GroupButton(
                group = ExpenseGroup.DAILY,
                emoji = "🛒",
                isSelected = selectedGroup == ExpenseGroup.DAILY,
                onClick = { onGroupSelected(ExpenseGroup.DAILY) },
                modifier = Modifier.weight(1f)
            )
            GroupButton(
                group = ExpenseGroup.INCIDENTAL,
                emoji = "🎲",
                isSelected = selectedGroup == ExpenseGroup.INCIDENTAL,
                onClick = { onGroupSelected(ExpenseGroup.INCIDENTAL) },
                modifier = Modifier.weight(1f)
            )
        }
        // Row 2: Fixed, Investment
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GroupButton(
                group = ExpenseGroup.FIXED,
                emoji = "📅",
                isSelected = selectedGroup == ExpenseGroup.FIXED,
                onClick = { onGroupSelected(ExpenseGroup.FIXED) },
                modifier = Modifier.weight(1f)
            )
            GroupButton(
                group = ExpenseGroup.INVESTMENT,
                emoji = "📈",
                isSelected = selectedGroup == ExpenseGroup.INVESTMENT,
                onClick = { onGroupSelected(ExpenseGroup.INVESTMENT) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GroupButton(
    group: ExpenseGroup,
    emoji: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0xFFE8EAF6) else Color(0xFFF5F5F5))
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = if (isSelected) Color(0xFF5C6BC0) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(text = emoji, fontSize = 16.sp)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = group.displayName,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) Color(0xFF3F51B5) else TextPrimary
            )
        }
    }
}

@Composable
private fun EmojiGrid(
    selectedEmoji: String,
    onEmojiSelected: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        modifier = Modifier
            .height(200.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFAFAFA))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(emojiIcons) { emoji ->
            val isSelected = emoji == selectedEmoji
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isSelected) Color.White else Color.Transparent)
                    .then(
                        if (isSelected) Modifier.border(2.dp, Color(0xFF5C6BC0), RoundedCornerShape(10.dp))
                        else Modifier
                    )
                    .clickable { onEmojiSelected(emoji) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 22.sp
                )
            }
        }
    }
}

@Composable
private fun SaveButton(
    enabled: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .height(52.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color(0xFF5C6BC0),
            disabledContainerColor = Color(0xFFE0E0E0)
        )
    ) {
        Text(
            text = "Save Category",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}
