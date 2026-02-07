package com.chulo.kaching.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Entity(tableName = "user_profiles")
@Serializable
data class UserProfile(
    @PrimaryKey val id: String, // Supabase Auth User ID
    val username: String,       // Unique login identifier
    val nickname: String,       // Display name (changeable)
    val email: String? = null,
    val avatarUrl: String? = null,
    val googleEmail: String? = null  // Linked Gmail address (null if not linked)
)
