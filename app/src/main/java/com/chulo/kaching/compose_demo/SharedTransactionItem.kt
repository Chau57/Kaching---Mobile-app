package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import com.chulo.kaching.data.WalletType

// Dark green color for new transaction highlighting
private val NewTransactionHighlightColor = Color(0xFF2E7D32)

// Shared UI Model
data class DashboardTransaction(
    val id: Int = 0,
    val title: String,
    val amount: String,
    val rawAmount: Long = 0L, 
    val date: String,
    val emoji: String,
    val color: Color,
    val isExpense: Boolean,
    
    val content: String = "",
    val category: String = "",
    val timestamp: Long = 0L,
    val walletType: WalletType = WalletType.CASH,
    val isNew: Boolean = false // Flag for new transaction highlighting
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SharedTransactionItem(
    transaction: DashboardTransaction, 
    onClick: () -> Unit
) {
    // Resolve category info for proper icon/color using central helper
    val categoryInfo = if (transaction.category.isNotEmpty()) {
        getCategoryById(transaction.category)
    } else null
    
    val displayColor = categoryInfo?.color ?: transaction.color
    val displayEmoji = categoryInfo?.emoji ?: transaction.emoji
    val iconResId = categoryInfo?.iconResId
    val displayName = categoryInfo?.name ?: transaction.title
    
    // Logic: If we have a category name, show it as title. 
    // If not, show original title (which might be "Grocery Shopping" etc.)
    // But Dashboard usually sets title to "Grocery Shopping" or Category Name.
    // Let's prefer the passed title, but if it matches category ID, use localized name.
    
    val titleText = if (transaction.title.equals(transaction.category, ignoreCase = true)) {
        categoryInfo?.name ?: transaction.title
    } else transaction.title
    
    // Card with optional highlighting border for new transactions
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (transaction.isNew) {
                    Modifier.border(
                        width = 2.dp,
                        color = NewTransactionHighlightColor,
                        shape = RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(displayColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                if (iconResId != null && iconResId != 0) {
                    Icon(
                        painter = painterResource(id = iconResId),
                        contentDescription = null,
                        tint = displayColor,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = displayEmoji,
                        fontSize = 20.sp
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFF1A1A2E) // TextPrimary
                )
                Text(
                    text = transaction.date,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6B7280) // TextSecondary
                )
                
                // Wallet Source Indicator
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = if (transaction.walletType == WalletType.DIGITAL) R.drawable.ic_digital else R.drawable.ic_cash),
                        contentDescription = null,
                        tint = if (transaction.walletType == WalletType.DIGITAL) Color(0xFF4CAF50) else Color(0xFFFFB300),
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (transaction.walletType == WalletType.DIGITAL) "Digital" else "Cash",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF6B7280),
                        fontSize = 10.sp
                    )
                }
            }
            
            Text(
                text = (if (transaction.isExpense) "- " else "+ ") + transaction.amount,
                color = if (transaction.isExpense) Color(0xFFE53935) else Color(0xFF43A047), // Expense/Income colors
                fontWeight = FontWeight.Bold
            )
        }
    }
}
