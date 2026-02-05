package com.chulo.kaching.ui

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.*
import com.chulo.kaching.data.PendingTransaction
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

/**
 * Dialog-style Activity for approving/rejecting a new transaction.
 * Shows as an overlay popup when a new transaction is detected.
 */
class TransactionApprovalActivity : ComponentActivity() {
    
    companion object {
        const val EXTRA_TRANSACTION_ID = "transaction_id"
        const val EXTRA_AMOUNT = "amount"
        const val EXTRA_CONTENT = "content"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_IS_EXPENSE = "is_expense"
        const val EXTRA_TIMESTAMP = "timestamp"
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Make this activity appear as a floating dialog
        window.setFlags(
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        )
        
        // Get transaction data from intent
        val transactionId = intent.getIntExtra(EXTRA_TRANSACTION_ID, -1)
        val amount = intent.getLongExtra(EXTRA_AMOUNT, 0)
        val content = intent.getStringExtra(EXTRA_CONTENT) ?: ""
        val category = intent.getStringExtra(EXTRA_CATEGORY) ?: "General"
        val isExpense = intent.getBooleanExtra(EXTRA_IS_EXPENSE, true)
        val timestamp = intent.getLongExtra(EXTRA_TIMESTAMP, System.currentTimeMillis())
        
        val app = application as KachingApplication
        val pendingRepository = app.pendingRepository
        
        setContent {
            KachingComposeTheme {
                TransactionApprovalDialog(
                    transactionId = transactionId,
                    amount = amount,
                    content = content,
                    category = category,
                    isExpense = isExpense,
                    onApprove = {
                        kotlinx.coroutines.MainScope().launch {
                            // Get the pending transaction and approve it
                            val pending = pendingRepository.getAllPending()
                                .find { it.id == transactionId }
                            pending?.let { pendingRepository.approveTransaction(it) }
                            finish()
                        }
                    },
                    onReject = {
                        kotlinx.coroutines.MainScope().launch {
                            // Get the pending transaction and reject it
                            val pending = pendingRepository.getAllPending()
                                .find { it.id == transactionId }
                            pending?.let { pendingRepository.rejectTransaction(it) }
                            finish()
                        }
                    },
                    onDismiss = {
                        // Just close dialog, leave in pending
                        finish()
                    }
                )
            }
        }
    }
}

@Composable
fun TransactionApprovalDialog(
    transactionId: Int,
    amount: Long,
    content: String,
    category: String,
    isExpense: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onDismiss: () -> Unit
) {
    // Format amount
    val formatter = NumberFormat.getNumberInstance(Locale("vi", "VN"))
    val formattedAmount = formatter.format(amount)
    val amountText = if (isExpense) "-$formattedAmount đ" else "+$formattedAmount đ"
    val amountColor = if (isExpense) Error else Primary
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header with gradient
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(Primary, PrimaryDark)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isExpense) "💸" else "💰",
                        fontSize = 28.sp
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Title
                Text(
                    text = "New Transaction Detected",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "Do you want to add this transaction?",
                    fontSize = 14.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Transaction details card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = PrimaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Amount
                        Text(
                            text = amountText,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = amountColor,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center
                        )
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        
                        // Content
                        if (content.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Description",
                                    fontSize = 12.sp,
                                    color = TextSecondary
                                )
                                Text(
                                    text = content,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 2
                                )
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(8.dp))
                        
                        // Category
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Category",
                                fontSize = 12.sp,
                                color = TextSecondary
                            )
                            Text(
                                text = category,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = Primary
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Reject button
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = Error
                        ),
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Error)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Decline",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    
                    // Accept button
                    Button(
                        onClick = onApprove,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Primary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Accept",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(12.dp))
                
                // Later button
                TextButton(onClick = onDismiss) {
                    Text(
                        text = "Review Later",
                        fontSize = 14.sp,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}
