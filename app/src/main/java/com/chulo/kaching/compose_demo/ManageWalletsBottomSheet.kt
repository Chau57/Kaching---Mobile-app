@file:OptIn(ExperimentalMaterial3Api::class)

package com.chulo.kaching.compose_demo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.R
import java.text.NumberFormat
import java.util.*

/**
 * Manage Wallets Bottom Sheet
 * 
 * Material 3 ModalBottomSheet for managing Digital and Cash wallets.
 */

data class WalletInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val iconResId: Int,
    val iconBackgroundColor: Color,
    val balance: Long
)

@Composable
fun ManageWalletsBottomSheet(
    digitalWalletBalance: Long,
    cashWalletBalance: Long,
    onDismiss: () -> Unit,
    onDigitalWalletClick: () -> Unit,
    onCashWalletClick: () -> Unit,
    onBalanceChange: (String, Long) -> Unit, // type (digital/cash), newBalance
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    var showEditDialog by remember { mutableStateOf<WalletInfo?>(null) }

    val digitalWallet = WalletInfo(
        id = "digital",
        name = "Digital Wallet",
        subtitle = "Sync from Bank/SMS",
        iconResId = R.drawable.ic_digital,
        iconBackgroundColor = Color(0xFF4CAF50), // Green
        balance = digitalWalletBalance
    )
    
    val cashWallet = WalletInfo(
        id = "cash",
        name = "Cash Wallet",
        subtitle = "Manual & OCR entries",
        iconResId = R.drawable.ic_cash,
        iconBackgroundColor = Color(0xFFFFB300), // Amber
        balance = cashWalletBalance
    )

    if (showEditDialog != null) {
        BalanceAdjustmentDialog(
            walletName = showEditDialog!!.name,
            currentBalance = showEditDialog!!.balance,
            onDismiss = { showEditDialog = null },
            onConfirm = { newBalance ->
                onBalanceChange(showEditDialog!!.id, newBalance)
                showEditDialog = null
            }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = null // Custom header instead
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            // Header
            ManageWalletsHeader(onClose = onDismiss)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Wallet Cards
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Digital Wallet Card
                WalletCard(
                    wallet = digitalWallet,
                    onClick = { showEditDialog = digitalWallet },
                    onEdit = { showEditDialog = digitalWallet }
                )
                
                // Cash Wallet Card
                WalletCard(
                    wallet = cashWallet,
                    onClick = { showEditDialog = cashWallet },
                    onEdit = { showEditDialog = cashWallet }
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun BalanceAdjustmentDialog(
    walletName: String,
    currentBalance: Long,
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit
) {
    var text by remember { mutableStateOf(currentBalance.toString()) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Set Balance for $walletName") },
        text = {
            Column {
                Text("Enter the actual current balance. An adjustment transaction will be created.", fontSize = 14.sp)
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.all { c -> c.isDigit() || c == '-' }) text = it },
                    label = { Text("Balance") },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = text.toLongOrNull()
                if (value != null) {
                    onConfirm(value)
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun ManageWalletsHeader(
    onClose: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        // Title centered
        Text(
            text = "Manage Wallets",
            modifier = Modifier.align(Alignment.Center),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary
        )
        
        // Close icon on the right
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close",
                tint = TextSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun WalletCard(
    wallet: WalletInfo,
    onClick: () -> Unit,
    onEdit: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = rememberRipple(bounded = true, color = Primary),
                onClick = onClick
            ),
        shape = RoundedCornerShape(16.dp),
        color = Primary.copy(alpha = 0.06f), // Very light tint of primary color
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon in circular container
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(wallet.iconBackgroundColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = wallet.iconResId),
                    contentDescription = wallet.name,
                    tint = Color.Unspecified, // Use icon's own colors
                    modifier = Modifier.size(28.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(14.dp))
            
            // Title and Subtitle
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = wallet.name,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                
                Spacer(modifier = Modifier.height(2.dp))
                
                Text(
                    text = wallet.subtitle,
                    fontSize = 13.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Amount
            Text(
                text = formatCurrency(wallet.balance),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = if (wallet.balance >= 0) Income else Expense
            )
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Edit Icon
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = "Edit ${wallet.name}",
                    tint = TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

private fun formatCurrency(amount: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    return "${formatter.format(amount)}đ"
}

/**
 * Stateless version for previewing
 */
@Composable
fun ManageWalletsContent(
    digitalWalletBalance: Long = 2_500_000,
    cashWalletBalance: Long = 850_000,
    onClose: () -> Unit = {},
    onDigitalWalletClick: () -> Unit = {},
    onCashWalletClick: () -> Unit = {},
    onDigitalWalletEdit: () -> Unit = {},
    onCashWalletEdit: () -> Unit = {}
) {
    val digitalWallet = WalletInfo(
        id = "digital",
        name = "Digital Wallet",
        subtitle = "Sync from Bank/SMS",
        iconResId = R.drawable.ic_digital,
        iconBackgroundColor = Color(0xFF4CAF50),
        balance = digitalWalletBalance
    )
    
    val cashWallet = WalletInfo(
        id = "cash",
        name = "Cash Wallet",
        subtitle = "Manual & OCR entries",
        iconResId = R.drawable.ic_cash,
        iconBackgroundColor = Color(0xFFFFB300),
        balance = cashWalletBalance
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            ManageWalletsHeader(onClose = onClose)
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WalletCard(
                    wallet = digitalWallet,
                    onClick = onDigitalWalletClick,
                    onEdit = onDigitalWalletEdit
                )
                
                WalletCard(
                    wallet = cashWallet,
                    onClick = onCashWalletClick,
                    onEdit = onCashWalletEdit
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
