package com.chulo.kaching.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE id = :userId")
    fun getProfile(userId: String): Flow<UserProfile?>
    
    @Query("SELECT * FROM user_profiles WHERE id = :userId")
    suspend fun getProfileSync(userId: String): UserProfile?
    
    @Query("SELECT * FROM user_profiles WHERE username = :username")
    suspend fun getProfileByUsername(username: String): UserProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: UserProfile)
    
    @Query("DELETE FROM user_profiles")
    suspend fun clearAll()
}
