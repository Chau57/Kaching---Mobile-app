package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import com.chulo.kaching.data.WalletType

@Composable
fun TypeToggle(
    isExpense: Boolean,
    onTypeChange: (Boolean) -> Unit,
    isEnabled: Boolean = true
) {
    val disabledAlpha = if (isEnabled) 1f else 0.6f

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
                .background(if (isExpense) Expense.copy(alpha = disabledAlpha) else Color.Transparent)
                .then(if (isEnabled) Modifier.clickable { onTypeChange(true) } else Modifier)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Expense",
                    color = if (isExpense) Color.White else TextSecondary.copy(alpha = disabledAlpha),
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
                .background(if (!isExpense) Income.copy(alpha = disabledAlpha) else Color.Transparent)
                .then(if (isEnabled) Modifier.clickable { onTypeChange(false) } else Modifier)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Income",
                    color = if (!isExpense) Color.White else TextSecondary.copy(alpha = disabledAlpha),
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
        }
        
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Cash Wallet") },
                onClick = {
                    onWalletSelected(WalletType.CASH)
                    expanded = false
                },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_cash), null, tint = Color(0xFFFFB300))
                }
            )
            DropdownMenuItem(
                text = { Text("Digital Wallet") },
                onClick = {
                    onWalletSelected(WalletType.DIGITAL)
                    expanded = false
                },
                leadingIcon = {
                    Icon(painterResource(R.drawable.ic_digital), null, tint = Color(0xFF4CAF50))
                }
            )
        }
    }
}
