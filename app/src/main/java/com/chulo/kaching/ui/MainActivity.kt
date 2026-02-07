package com.chulo.kaching.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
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

    private val pendingRepository by lazy {
        (application as KachingApplication).pendingRepository
    }

    private val isAuthenticatedState = mutableStateOf<Boolean?>(null)
    private val isDataReadyState = mutableStateOf(false)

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

            val userId = app.authRepository.effectiveUserId ?: return@launch

            // Only show when there is at least one pending AND it is newer than what user has seen.
            val latestDetectedAt = app.pendingRepository.getLatestDetectedAt()
            if (latestDetectedAt <= 0L) return@launch

            val prefs = getSharedPreferences("kaching_pending", MODE_PRIVATE)
            val lastSeenKey = "pending_last_seen_detected_at_$userId"
            val lastSeen = prefs.getLong(lastSeenKey, 0L)

            if (latestDetectedAt > lastSeen) {
                prefs.edit().putLong(lastSeenKey, latestDetectedAt).apply()
                showPendingTransactionsDialog(0)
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
        val splashScreen = installSplashScreen()
        splashScreen.setKeepOnScreenCondition { !isDataReadyState.value }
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

        lifecycleScope.launch {
            authRepository.sessionStatus.collectLatest { status ->
                val isAuth = when (status) {
                    is SessionStatus.Authenticated -> true
                    is SessionStatus.NotAuthenticated -> false
                    else -> null
                }
                isAuthenticatedState.value = isAuth

                if (isAuth == true) {
                    // Allow pending popup to show again after re-login
                    (application as KachingApplication).isPendingPopupShownThisSession = false
                    isDataReadyState.value = false

                    try {
                        // Use SyncManager for robust sync (fixes missing data/ID issues)
                        syncManager.syncTransactions(this@MainActivity)
                        // Sync budgets from Supabase (fix: budget data was not displayed after login)
                        syncManager.syncBudgets()

                        // Sync pending transactions (push local unsynced + pull remote)
                        pendingRepository.syncUnsyncedToSupabase()
                        pendingRepository.pullFromSupabase()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    // Sync user profile to preferences with all fields
                    // Retry a few times if profile is not immediately available
                    var profile = authRepository.getCurrentProfile()
                    val userId = authRepository.effectiveUserId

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
                    com.chulo.kaching.util.UserPreferences.init(this@MainActivity)

                    // Data is ready, dismiss system splash
                    isDataReadyState.value = true

                    // After pending has been pulled, check and show popup if needed
                    checkPendingTransactions()
                } else if (isAuth == false) {
                    // Not authenticated: dismiss system splash immediately
                    isDataReadyState.value = true
                } else {
                    // Unknown auth state: keep system splash
                    isDataReadyState.value = false
                }
            }
        }

        setContent {
            KachingComposeTheme {
                val isAuthenticated by isAuthenticatedState
                val isDataReady by isDataReadyState

                when (isAuthenticated) {
                    null -> {
                        // System splash is kept on-screen; render a minimal placeholder.
                        Box(modifier = Modifier.fillMaxSize())
                    }

                    false -> {
                        AuthNavigation(
                            onAuthSuccess = {
                                // No-op: sessionStatus collector is the single source of truth.
                            }
                        )
                    }

                    true -> {
                        if (!isDataReady) {
                            // System splash is kept on-screen until data is ready.
                            Box(modifier = Modifier.fillMaxSize())
                        } else {
                            MainScreen(
                                onLogout = {
                                    lifecycleScope.launch {
                                        val app = application as KachingApplication
                                        // Best-effort sync before logout
                                        try {
                                            syncManager.syncTransactions(this@MainActivity)
                                            pendingRepository.syncUnsyncedToSupabase()
                                        } catch (e: Exception) {
                                            e.printStackTrace()
                                        }

                                        authRepository.signOut()
                                        com.chulo.kaching.util.UserPreferences.clear(this@MainActivity)
                                        getSharedPreferences("kaching_sync", MODE_PRIVATE).edit().clear().apply()

                                        // Allow pending popup to show again next login
                                        app.isPendingPopupShownThisSession = false

                                        // State will also be updated by sessionStatus, but set it eagerly.
                                        isAuthenticatedState.value = false
                                        isDataReadyState.value = true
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

