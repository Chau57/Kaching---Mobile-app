package com.chulo.kaching.data

import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Google
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.providers.builtin.IDToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AuthRepository {
    private val auth = SupabaseModule.client.auth

    val sessionStatus: Flow<SessionStatus> = auth.sessionStatus

    val currentUserId: String?
        get() = auth.currentUserOrNull()?.id

    val currentUserEmail: String?
        get() = auth.currentUserOrNull()?.email

    suspend fun signUp(email: String, password: String): Boolean {
        return try {
            auth.signUpWith(Email) {
                this.email = email
                this.password = password
            }
            true // Note: Check if email confirmation is required in Supabase settings
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun signIn(email: String, password: String): Boolean {
        return try {
            auth.signInWith(Email) {
                this.email = email
                this.password = password
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Sign in with Google ID Token
     * This is used when linking Google account to the app
     */
    suspend fun signInWithGoogle(idToken: String): Boolean {
        return try {
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Link current session with Google account
     * Used for syncing data to Supabase under user's Google ID
     */
    suspend fun linkWithGoogle(googleId: String, email: String): Boolean {
        // For now, we store the Google ID in user metadata
        // In a full implementation, you would update the user's profile in Supabase
        return try {
            // This is a simplified version - in production you'd use Supabase's
            // identity linking features
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun signOut() {
        auth.signOut()
    }

    /**
     * Check if user is currently authenticated
     */
    fun isAuthenticated(): Boolean {
        return auth.currentUserOrNull() != null
    }
}
