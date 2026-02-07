package com.chulo.kaching.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingTransactionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(pendingTransaction: PendingTransaction): Long

    @Update
    suspend fun update(pendingTransaction: PendingTransaction)

    @Delete
    suspend fun delete(pendingTransaction: PendingTransaction)

    @Query("SELECT * FROM pending_transactions WHERE userId = :userId ORDER BY detectedAt DESC")
    suspend fun getAllForUser(userId: String): List<PendingTransaction>

    @Query("SELECT * FROM pending_transactions WHERE userId = :userId ORDER BY detectedAt DESC")
    fun getAllFlowForUser(userId: String): Flow<List<PendingTransaction>>

    @Query("SELECT * FROM pending_transactions WHERE id = :id")
    suspend fun getById(id: Int): PendingTransaction?

    @Query("DELETE FROM pending_transactions WHERE id = :id")
    suspend fun deleteById(id: Int)
    
    @Query("SELECT COUNT(*) FROM pending_transactions WHERE userId = :userId")
    suspend fun getCountForUser(userId: String): Int

    @Query("SELECT MAX(detectedAt) FROM pending_transactions WHERE userId = :userId")
    suspend fun getLatestDetectedAtForUser(userId: String): Long?

    @Query("DELETE FROM pending_transactions WHERE userId = :userId")
    suspend fun deleteAllForUser(userId: String)

    @Query("DELETE FROM pending_transactions")
    suspend fun deleteAll()
    
    @Query("SELECT * FROM pending_transactions WHERE userId = :userId AND isSynced = 0")
    suspend fun getUnsyncedForUser(userId: String): List<PendingTransaction>
    
    @Query("SELECT * FROM pending_transactions WHERE remoteId = :remoteId AND userId = :userId")
    suspend fun getByRemoteId(remoteId: Long, userId: String): PendingTransaction?
    
    @Insert
    suspend fun insertAll(pendingTransactions: List<PendingTransaction>)
}
