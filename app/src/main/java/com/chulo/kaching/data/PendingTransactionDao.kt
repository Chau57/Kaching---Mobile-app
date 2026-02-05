package com.chulo.kaching.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingTransactionDao {
    @Insert
    suspend fun insert(pendingTransaction: PendingTransaction): Long

    @Delete
    suspend fun delete(pendingTransaction: PendingTransaction)

    @Query("SELECT * FROM pending_transactions ORDER BY detectedAt DESC")
    suspend fun getAll(): List<PendingTransaction>

    @Query("DELETE FROM pending_transactions WHERE id = :id")
    suspend fun deleteById(id: Int)
    
    @Query("SELECT COUNT(*) FROM pending_transactions")
    suspend fun getCount(): Int

    @Query("SELECT * FROM pending_transactions ORDER BY detectedAt DESC")
    fun getAllFlow(): Flow<List<PendingTransaction>>
}
