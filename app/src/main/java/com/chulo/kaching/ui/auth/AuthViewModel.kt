package com.chulo.kaching.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.data.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Authentication states for Login/Register screens
 */
sealed class AuthState {
    object Idle : AuthState()
    object Loading : AuthState()
    data class Success(val message: String = "") : AuthState()
    data class Error(val message: String) : AuthState()
}

/**
 * ViewModel for managing authentication state and operations
 */
class AuthViewModel : ViewModel() {
    
    private val authRepository = AuthRepository()
    
    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    // Form fields
    private val _email = MutableStateFlow("")
    val email: StateFlow<String> = _email.asStateFlow()
    
    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()
    
    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()
    
    // Validation errors
    private val _emailError = MutableStateFlow<String?>(null)
    val emailError: StateFlow<String?> = _emailError.asStateFlow()
    
    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()
    
    private val _confirmPasswordError = MutableStateFlow<String?>(null)
    val confirmPasswordError: StateFlow<String?> = _confirmPasswordError.asStateFlow()
    
    /**
     * Update email field
     */
    fun updateEmail(value: String) {
        _email.value = value
        _emailError.value = null
    }
    
    /**
     * Update password field
     */
    fun updatePassword(value: String) {
        _password.value = value
        _passwordError.value = null
    }
    
    /**
     * Update confirm password field
     */
    fun updateConfirmPassword(value: String) {
        _confirmPassword.value = value
        _confirmPasswordError.value = null
    }
    
    /**
     * Validate email format
     */
    private fun validateEmail(): Boolean {
        val emailValue = _email.value.trim()
        return when {
            emailValue.isEmpty() -> {
                _emailError.value = "Please enter email"
                false
            }
            !android.util.Patterns.EMAIL_ADDRESS.matcher(emailValue).matches() -> {
                _emailError.value = "Invalid email format"
                false
            }
            else -> {
                _emailError.value = null
                true
            }
        }
    }
    
    /**
     * Validate password
     */
    private fun validatePassword(): Boolean {
        val passwordValue = _password.value
        return when {
            passwordValue.isEmpty() -> {
                _passwordError.value = "Please enter password"
                false
            }
            passwordValue.length < 6 -> {
                _passwordError.value = "Password must be at least 6 characters"
                false
            }
            else -> {
                _passwordError.value = null
                true
            }
        }
    }
    
    /**
     * Validate confirm password matches password
     */
    private fun validateConfirmPassword(): Boolean {
        val passwordValue = _password.value
        val confirmValue = _confirmPassword.value
        return when {
            confirmValue.isEmpty() -> {
                _confirmPasswordError.value = "Please confirm password"
                false
            }
            confirmValue != passwordValue -> {
                _confirmPasswordError.value = "Passwords do not match"
                false
            }
            else -> {
                _confirmPasswordError.value = null
                true
            }
        }
    }
    
    /**
     * Sign in with email and password
     */
    fun signIn() {
        if (!validateEmail() || !validatePassword()) {
            return
        }
        
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val success = authRepository.signIn(
                    email = _email.value.trim(),
                    password = _password.value
                )
                if (success) {
                    _authState.value = AuthState.Success("Login successful!")
                } else {
                    _authState.value = AuthState.Error("Invalid email or password")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "An error occurred")
            }
        }
    }
    
    /**
     * Sign up with email and password
     */
    fun signUp() {
        val emailValid = validateEmail()
        val passwordValid = validatePassword()
        val confirmValid = validateConfirmPassword()
        
        if (!emailValid || !passwordValid || !confirmValid) {
            return
        }
        
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val success = authRepository.signUp(
                    email = _email.value.trim(),
                    password = _password.value
                )
                if (success) {
                    _authState.value = AuthState.Success("Registration successful! Please check your email to confirm.")
                } else {
                    _authState.value = AuthState.Error("Could not register. Email may already be in use.")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "An error occurred")
            }
        }
    }
    
    /**
     * Sign in with Google ID Token
     */
    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                val success = authRepository.signInWithGoogle(idToken)
                if (success) {
                    _authState.value = AuthState.Success("Google sign-in successful!")
                } else {
                    _authState.value = AuthState.Error("Could not sign in with Google")
                }
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "An error occurred")
            }
        }
    }
    
    /**
     * Reset auth state to idle
     */
    fun resetState() {
        _authState.value = AuthState.Idle
    }
    
    /**
     * Clear all form fields
     */
    fun clearForm() {
        _email.value = ""
        _password.value = ""
        _confirmPassword.value = ""
        _emailError.value = null
        _passwordError.value = null
        _confirmPasswordError.value = null
    }
    
    /**
     * Check if user is currently authenticated
     */
    fun isAuthenticated(): Boolean {
        return authRepository.isAuthenticated()
    }
    
    /**
     * Sign out current user
     */
    fun signOut() {
        viewModelScope.launch {
            authRepository.signOut()
            clearForm()
            _authState.value = AuthState.Idle
        }
    }
}
