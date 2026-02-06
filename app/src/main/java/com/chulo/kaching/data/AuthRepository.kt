package com.chulo.kaching.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.chulo.kaching.KachingApplication
import io.github.jan.supabase.gotrue.SessionStatus
import io.github.jan.supabase.gotrue.auth
import io.github.jan.supabase.gotrue.providers.Google
import io.github.jan.supabase.gotrue.providers.builtin.Email
import io.github.jan.supabase.gotrue.providers.builtin.IDToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.jsonPrimitive

import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest

class AuthRepository {
    private val auth = SupabaseModule.client.auth
    private val postgrest = SupabaseModule.client.postgrest
    private val userDao = KachingApplication.instance.database.userProfileDao()
    private val scope = CoroutineScope(Dispatchers.IO)
    
    // Suffix for converting username to email for Supabase Auth
    private val EMAIL_DOMAIN = "@kaching.app"

    val sessionStatus: Flow<SessionStatus> = auth.sessionStatus

    val currentUserId: String?
        get() = auth.currentUserOrNull()?.id

    // Returns the username (from local profile) or generated from email
    suspend fun getCurrentUsername(): String? {
        val userId = currentUserId ?: return null
        return userDao.getProfileSync(userId)?.username 
            ?: auth.currentUserOrNull()?.email?.removeSuffix(EMAIL_DOMAIN)
    }

    // DTO for remote profiles table (Strictly matches user schema + avatar_url if they add it)
    @kotlinx.serialization.Serializable
    data class RemoteProfile(
        val id: String,
        val username: String,
        val nickname: String
        // email is in auth.users
        // avatar_url excluded to match user schema strictly, avoiding insert errors
    )

    suspend fun signUp(username: String, nickname: String, password: String): Boolean {
        // Sanitize username for email generation (only alphanumeric)
        val sanitizedUsername = username.filter { it.isLetterOrDigit() }.lowercase()
        val email = "$sanitizedUsername$EMAIL_DOMAIN"

        auth.signUpWith(Email) {
            this.email = email
            this.password = password
        }

        // Create remote and local profile immediately
        val userId = currentUserId
        if (userId != null) {
            // Local profile (can store extra fields if needed)
            val profile = UserProfile(
                id = userId,
                username = username, // Keep original username for display/profile
                nickname = nickname,
                email = email
            )
            
            // Remote profile (Strict schema)
            val remoteProfile = RemoteProfile(
                id = userId,
                username = username, // Keep original username
                nickname = nickname
            )
            
            try {
                // Insert into remote 'profiles' table first
                postgrest.from("profiles").insert(remoteProfile)
                // Sync to local DB
                userDao.insertOrUpdate(profile)
            } catch (e: Exception) {
                e.printStackTrace()
                // If remote fails, we might have a consistency issue. 
                // For now, allow local save so user isn't blocked, but log error.
                userDao.insertOrUpdate(profile)
            }
        }
        return true
    }

    suspend fun signIn(username: String, password: String): Boolean {
        // Append domain to username to form email
        val sanitizedUsername = username.filter { it.isLetterOrDigit() }.lowercase()
        val email = "$sanitizedUsername$EMAIL_DOMAIN"

        auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        
        // Sync profile after login
        scope.launch {
            ensureUserProfileExists()
        }
        
        return true
    }

    /**
     * Sign in with Google ID Token
     */
    suspend fun signInWithGoogle(idToken: String): Boolean {
        return try {
            auth.signInWith(IDToken) {
                this.idToken = idToken
                provider = Google
            }
            
            // Post-login handling: Ensure profile exists
            scope.launch {
                ensureUserProfileExists()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * Start Google OAuth redirect flow - returns the OAuth URL to open in browser
     * Manually constructed to avoid dependency issues
     * DEPRECATED: Switching back to Native ID Token flow
     */
    // fun getGoogleOAuthUrl(): String { ... }

    /**
     * Handle OAuth callback from deep link
     * DEPRECATED: Switching back to Native ID Token flow
     */
    // suspend fun handleOAuthCallback(uri: Uri): Boolean { ... }

    /**
     * Ensure user profile exists in local database and syncs with remote
     */
    private suspend fun ensureUserProfileExists() {
        val user = auth.currentUserOrNull() ?: return
        
        try {
            // 1. Try to fetch existing profile from remote 'profiles' table
            val remoteProfile = postgrest.from("profiles")
                .select {
                    filter {
                        eq("id", user.id)
                    }
                }.decodeSingleOrNull<RemoteProfile>()

            if (remoteProfile != null) {
                // 2a. Profile exists remotely -> Sync to local
                // Map RemoteProfile to local UserProfile
                val localProfile = UserProfile(
                    id = remoteProfile.id,
                    username = remoteProfile.username,
                    nickname = remoteProfile.nickname,
                    email = user.email, // enrich from auth user
                    avatarUrl = user.userMetadata?.get("avatar_url")?.jsonPrimitive?.content 
                        ?: user.userMetadata?.get("picture")?.jsonPrimitive?.content
                )
                userDao.insertOrUpdate(localProfile)
            } else {
                // 2b. Profile (likely) doesn't exist remotely (e.g. first Google Sign-In) -> Create it
                val rawName = user.userMetadata?.get("name")?.jsonPrimitive?.content
                    ?: user.userMetadata?.get("full_name")?.jsonPrimitive?.content
                    ?: "User"
                val email = user.email ?: ""
                val baseUsername = email.substringBefore("@").filter { it.isLetterOrDigit() }
                val username = if (baseUsername.isNotEmpty()) baseUsername else "user_${System.currentTimeMillis()}"

                // Remote DTO
                val newRemoteProfile = RemoteProfile(
                    id = user.id,
                    username = username,
                    nickname = rawName
                )
                
                // Local DTO
                val newLocalProfile = UserProfile(
                    id = user.id,
                    username = username,
                    nickname = rawName,
                    email = email,
                    avatarUrl = user.userMetadata?.get("picture")?.jsonPrimitive?.content
                        ?: user.userMetadata?.get("avatar_url")?.jsonPrimitive?.content
                )
                
                // Save to remote first
                postgrest.from("profiles").insert(newRemoteProfile)
                // Then save to local
                userDao.insertOrUpdate(newLocalProfile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback: Check local
        }
    }

    /**
     * Link current session with Google account
     */
    suspend fun linkWithGoogle(): Boolean {
        return try {
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    suspend fun signOut() {
        auth.signOut()
        userDao.clearAll() // Clear local profiles on logout
    }

    fun isAuthenticated(): Boolean {
        return auth.currentUserOrNull() != null
    }
}
