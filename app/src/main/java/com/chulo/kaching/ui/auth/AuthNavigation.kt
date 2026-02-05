package com.chulo.kaching.ui.auth

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/**
 * Navigation routes for authentication flow
 */
object AuthRoutes {
    const val LOGIN = "login"
    const val REGISTER = "register"
}

/**
 * Authentication Navigation Host
 * Manages navigation between Login and Register screens
 */
@Composable
fun AuthNavigation(
    onAuthSuccess: () -> Unit
) {
    val navController = rememberNavController()
    // Share the same ViewModel across auth screens
    val authViewModel: AuthViewModel = viewModel()
    
    NavHost(
        navController = navController,
        startDestination = AuthRoutes.LOGIN
    ) {
        composable(AuthRoutes.LOGIN) {
            LoginScreen(
                onNavigateToRegister = {
                    authViewModel.clearForm()
                    navController.navigate(AuthRoutes.REGISTER)
                },
                onLoginSuccess = onAuthSuccess,
                viewModel = authViewModel
            )
        }
        
        composable(AuthRoutes.REGISTER) {
            RegisterScreen(
                onNavigateToLogin = {
                    authViewModel.clearForm()
                    navController.popBackStack()
                },
                onRegisterSuccess = {
                    // After registration, go back to login
                    navController.popBackStack()
                },
                viewModel = authViewModel
            )
        }
    }
}
