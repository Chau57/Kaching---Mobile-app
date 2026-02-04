package com.chulo.kaching.ui

import android.content.Context
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.KachingComposeTheme
import com.chulo.kaching.ui.screens.MainScreen
import com.chulo.kaching.util.LocaleHelper

/**
 * Main Activity - Entry point for the Jetpack Compose App.
 */
class MainActivity : AppCompatActivity() {
    
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    
    override fun onResume() {
        super.onResume()
        checkPendingTransactions()
    }
    
    private fun checkPendingTransactions() {
        lifecycleScope.launch {
            val app = application as KachingApplication
            val count = app.pendingRepository.getPendingCount()
            
            if (count > 0) {
                showPendingTransactionsDialog(count)
            }
        }
    }
    
    private fun showPendingTransactionsDialog(count: Int) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Pending Transactions")
            .setMessage("You have $count new transaction(s) waiting for approval.")
            .setPositiveButton("Review") { _, _ ->
                startActivity(android.content.Intent(this, PendingTransactionsActivity::class.java))
            }
            .setNegativeButton("Later", null)
            .show()
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            KachingComposeTheme {
                MainScreen()
            }
        }
    }
}
