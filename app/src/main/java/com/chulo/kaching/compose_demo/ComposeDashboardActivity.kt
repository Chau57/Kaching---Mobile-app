package com.chulo.kaching.compose_demo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier

class ComposeDashboardActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            KachingComposeTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DashboardScreen(
                        balance = 12450800L,
                        income = 4200000L,
                        expense = 1850000L,
                        transactions = getDummyTransactions(),
                        onSeeAllClick = {
                            startActivity(Intent(this@ComposeDashboardActivity, AllTransactionsActivity::class.java))
                        },
                        onTransactionClick = {}
                    )
                }
            }
        }
    }
}
