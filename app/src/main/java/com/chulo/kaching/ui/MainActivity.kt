package com.chulo.kaching.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.chulo.kaching.KachingApplication
import com.chulo.kaching.compose_demo.KachingComposeTheme
import com.chulo.kaching.data.AuthRepository
import com.chulo.kaching.ui.auth.AuthNavigation
import com.chulo.kaching.ui.screens.MainScreen
import com.chulo.kaching.util.LocaleHelper
import io.github.jan.supabase.gotrue.SessionStatus
import kotlinx.coroutines.flow.collectLatest

/**
 * Main Activity - Entry point for the Jetpack Compose App.
 * Handles authentication state and navigation.
 */
class MainActivity : AppCompatActivity() {
    
    private val authRepository = AuthRepository()
    
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.onAttach(newBase))
    }
    
    override fun onResume() {
        super.onResume()
        checkPendingTransactions()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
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
    
    // Injected (or retrieved manually) repository
    private val transactionRepository by lazy { 
        (application as KachingApplication).repository
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            KachingComposeTheme {
                // Track authentication state
                var isAuthenticated by remember { mutableStateOf<Boolean?>(null) }
                
                // Observe session status
                LaunchedEffect(Unit) {
                    authRepository.sessionStatus.collectLatest { status ->
                        val isAuth = when (status) {
                            is SessionStatus.Authenticated -> true
                            is SessionStatus.NotAuthenticated -> false
                            else -> null 
                        }
                        isAuthenticated = isAuth
                        
                        // If authenticated, sync transactions
                        if (isAuth == true) {
                            lifecycleScope.launch {
                                transactionRepository.syncTransactions()
                            }
                        }
                    }
                }
                
                // Show appropriate screen based on auth state
                when (isAuthenticated) {
                    null -> {
                        // Loading state - can show splash/loading screen
                    }
                    false -> {
                        // Not authenticated - show login/register screens
                        AuthNavigation(
                            onAuthSuccess = {
                                isAuthenticated = true
                            }
                        )
                    }
                    true -> {
                        // Authenticated - show main app
                        MainScreen(
                            onLogout = {
                                lifecycleScope.launch {
                                    authRepository.signOut()
                                    // Explicitly set state to false to force recomposition
                                    // Though sessionStatus collector should handle it, this is immediate feedback
                                    isAuthenticated = false
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

