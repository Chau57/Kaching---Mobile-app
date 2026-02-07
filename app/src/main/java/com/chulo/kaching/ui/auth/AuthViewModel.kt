package com.chulo.kaching.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.chulo.kaching.KachingApplication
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
    
    // Use shared AuthRepository from KachingApplication for consistent session state
    private val authRepository = KachingApplication.instance.authRepository

    private val _authState = MutableStateFlow<AuthState>(AuthState.Idle)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()
    
    // Form fields
    private val _username = MutableStateFlow("")
    val username: StateFlow<String> = _username.asStateFlow()

    private val _nickname = MutableStateFlow("")
    val nickname: StateFlow<String> = _nickname.asStateFlow()
    
    private val _password = MutableStateFlow("")
    val password: StateFlow<String> = _password.asStateFlow()
    
    private val _confirmPassword = MutableStateFlow("")
    val confirmPassword: StateFlow<String> = _confirmPassword.asStateFlow()
    
    // Validation errors
    private val _usernameError = MutableStateFlow<String?>(null)
    val usernameError: StateFlow<String?> = _usernameError.asStateFlow()

    private val _nicknameError = MutableStateFlow<String?>(null)
    val nicknameError: StateFlow<String?> = _nicknameError.asStateFlow()
    
    private val _passwordError = MutableStateFlow<String?>(null)
    val passwordError: StateFlow<String?> = _passwordError.asStateFlow()
    
    private val _confirmPasswordError = MutableStateFlow<String?>(null)
    val confirmPasswordError: StateFlow<String?> = _confirmPasswordError.asStateFlow()
    
    /**
     * Update username field
     */
    fun updateUsername(value: String) {
        _username.value = value.filter { it.isLetterOrDigit() || it == '_' || it == '.' }
        _usernameError.value = null
    }

    /**
     * Update nickname field
     */
    fun updateNickname(value: String) {
        _nickname.value = value
        _nicknameError.value = null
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
     * Validate username format
     */
    private fun validateUsername(): Boolean {
        val value = _username.value.trim()
        return when {
            value.isEmpty() -> {
                _usernameError.value = "Please enter username"
                false
            }
            value.length < 3 -> {
                _usernameError.value = "Username must be at least 3 characters"
                false
            }
            else -> {
                _usernameError.value = null
                true
            }
        }
    }

    private fun validateNickname(): Boolean {
        if (_nickname.value.isBlank()) {
            _nicknameError.value = "Please enter your name"
            return false
        }
        return true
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
        if (!validateUsername() || !validatePassword()) {
            return
        }
        
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                authRepository.signIn(
                    username = _username.value.trim(),
                    password = _password.value
                )
                _authState.value = AuthState.Success() // No toast message for login
            } catch (e: Exception) {
                val errorMessage = e.message ?: "Invalid username or password"
                _authState.value = AuthState.Error(errorMessage)
            }
        }
    }
    
    /**
     * Sign up with email and password
     */
    fun signUp() {
        val userValid = validateUsername()
        val passwordValid = validatePassword()
        val confirmValid = validateConfirmPassword()
        
        if (!userValid || !passwordValid || !confirmValid) {
            return
        }
        
        // Use username as default nickname
        val nicknameToUse = _nickname.value.trim().ifEmpty { _username.value.trim() }

        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                authRepository.signUp(
                    username = _username.value.trim(),
                    nickname = nicknameToUse,
                    password = _password.value
                )
                _authState.value = AuthState.Success("Registration successful!")
            } catch (e: Exception) {
                val errorMessage = e.message ?: "An error occurred"
                _authState.value = AuthState.Error(errorMessage)
            }
        }
    }
    
    /**
     * Sign in with Google ID Token (fallback method)
     */
    fun signInWithGoogle(idToken: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                authRepository.signInWithGoogle(idToken)
                _authState.value = AuthState.Success() // No toast message for Google sign-in
            } catch (e: Exception) {
                val errorMessage = e.message ?: "Could not sign in with Google"
                _authState.value = AuthState.Error(errorMessage)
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
        _username.value = ""
        _nickname.value = ""
        _password.value = ""
        _confirmPassword.value = ""
        _usernameError.value = null
        _nicknameError.value = null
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
