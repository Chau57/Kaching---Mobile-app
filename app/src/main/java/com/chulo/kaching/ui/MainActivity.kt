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
    
    // Use shared authRepository from KachingApplication for consistent session state
    private val authRepository by lazy {
        (application as KachingApplication).authRepository
    }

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
            
            // Only show if not already shown this session
            if (app.isPendingPopupShownThisSession) return@launch
            
            val count = app.pendingRepository.getPendingCount()
            
            if (count > 0) {
                app.isPendingPopupShownThisSession = true
                showPendingTransactionsDialog(count)
            }
        }
    }
    
    private fun showPendingTransactionsDialog(count: Int) {
        // Launch the transparent popup activity instead of a simple Alert Dialog
        val intent = Intent(this, TransactionApprovalActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        startActivity(intent)
    }
    
    // Injected (or retrieved manually) repository
    private val transactionRepository by lazy { 
        (application as KachingApplication).repository
    }
    
    private val syncManager by lazy {
        (application as KachingApplication).syncManager
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            KachingComposeTheme {
                // Track authentication state
                var isAuthenticated by remember { mutableStateOf<Boolean?>(null) }
                // Track data loading state (Splash)
                var isDataReady by remember { mutableStateOf(false) }
                
                // Observe session status
                LaunchedEffect(Unit) {
                    authRepository.sessionStatus.collectLatest { status ->
                        val isAuth = when (status) {
                            is SessionStatus.Authenticated -> true
                            is SessionStatus.NotAuthenticated -> false
                            else -> null 
                        }
                        isAuthenticated = isAuth
                        
                        // If authenticated, sync transactions and user profile
                        if (isAuth == true) {
                            lifecycleScope.launch {
                                // Show Splash/Loading
                                isDataReady = false
                                
                                try {
                                    // Use SyncManager for robust sync (fixes missing data/ID issues)
                                    syncManager.syncTransactions(this@MainActivity)
                                    // Sync budgets from Supabase (fix: budget data was not displayed after login)
                                    syncManager.syncBudgets()
                                    // Sync pending transactions from Supabase
                                    syncManager.syncPendingTransactions()
                                    // Also sync labels if needed
                                    // syncManager.syncGlobalLabels()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }

                                // Sync user profile to preferences with all fields
                                // Retry a few times if profile is not immediately available
                                var profile = authRepository.getCurrentProfile()
                                val userId = authRepository.effectiveUserId

                                // Retry up to 3 times with delay if profile not found
                                var retries = 0
                                while (profile == null && userId != null && retries < 3) {
                                    kotlinx.coroutines.delay(500)
                                    profile = authRepository.getCurrentProfile()
                                    retries++
                                }

                                if (profile != null && userId != null) {
                                    com.chulo.kaching.util.UserPreferences.saveProfile(
                                        context = this@MainActivity,
                                        userId = userId,
                                        displayName = profile.nickname,
                                        username = profile.username,
                                        email = profile.email ?: "",
                                        avatarUrl = profile.avatarUrl,
                                        googleEmail = profile.googleEmail
                                    )
                                }
                                // Initialize preferences after profile sync
                                com.chulo.kaching.util.UserPreferences.init(this@MainActivity)
                                
                                // Data is ready, dismiss splash
                                isDataReady = true
                            }
                        } else {
                            // If not authenticated, no data needed
                             isDataReady = true
                        }
                    }
                }
                
                when (isAuthenticated) {
                    null -> {
                        // Checking auth state...
                         com.chulo.kaching.ui.screens.SplashScreen()
                    }
                    false -> {
                        // Not authenticated - show login/register screens
                        AuthNavigation(
                            onAuthSuccess = {
                                // Do nothing here. 
                                // We rely on authRepository.sessionStatus collecting above to update isAuthenticated to true.
                                // This ensures a Single Source of Truth and avoids race conditions/double-updates.
                            }
                        )
                    }
                    true -> {
                        if (!isDataReady) {
                             com.chulo.kaching.ui.screens.SplashScreen()
                        } else {
                            // Authenticated & Ready - show main app
                            MainScreen(
                                onLogout = {
                                    lifecycleScope.launch {
                                        // Show loading/splash while we safely logout
                                        isDataReady = false
                                        
                                        // Try to push any pending changes before wiping data
                                        try {
                                             syncManager.syncTransactions(this@MainActivity)
                                        } catch (e: Exception) {
                                             e.printStackTrace()
                                             // Continue logout even if sync fails (failed safe effort)
                                        }
                                        
                                        authRepository.signOut()
                                        // CLEAR ALL USER PREFERENCES
                                        com.chulo.kaching.util.UserPreferences.clear(this@MainActivity)
                                        // Clear sync preferences for fresh sync on next login
                                        getSharedPreferences("kaching_sync", MODE_PRIVATE).edit().clear().apply()
                                        // Explicitly set state to false to force immediate UI update
                                        isAuthenticated = false
                                        isDataReady = false
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

