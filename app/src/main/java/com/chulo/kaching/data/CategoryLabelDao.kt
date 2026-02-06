package com.chulo.kaching.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO for category labels used in on-device ML training.
 */
@Dao
interface CategoryLabelDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(label: CategoryLabel): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(labels: List<CategoryLabel>)

    @Update
    suspend fun update(label: CategoryLabel)

    @Delete
    suspend fun delete(label: CategoryLabel)

    @Query("SELECT * FROM category_labels ORDER BY timestamp DESC")
    fun getAllLabels(): Flow<List<CategoryLabel>>

    @Query("SELECT * FROM category_labels WHERE userConfirmed = 1 ORDER BY timestamp DESC")
    fun getConfirmedLabels(): Flow<List<CategoryLabel>>

    @Query("SELECT * FROM category_labels WHERE categoryId = :categoryId")
    fun getLabelsByCategory(categoryId: String): Flow<List<CategoryLabel>>

    @Query("SELECT COUNT(*) FROM category_labels")
    suspend fun getLabelCount(): Int

    @Query("SELECT COUNT(*) FROM category_labels WHERE userConfirmed = 1")
    suspend fun getConfirmedLabelCount(): Int

    @Query("SELECT * FROM category_labels WHERE userConfirmed = 1")
    suspend fun getConfirmedLabelsSync(): List<CategoryLabel>

    @Query("SELECT * FROM category_labels WHERE inputText = :inputText LIMIT 1")
    suspend fun getLabelByInputText(inputText: String): CategoryLabel?

    @Query("DELETE FROM category_labels")
    suspend fun deleteAll()

    /**
     * Get category distribution for training data analysis.
     */
    @Query("""
        SELECT categoryId, categoryName, COUNT(*) as count 
        FROM category_labels 
        WHERE userConfirmed = 1 
        GROUP BY categoryId 
        ORDER BY count DESC
    """)
    fun getCategoryDistribution(): Flow<List<CategoryDistribution>>

    /**
     * Gets the most recent labels for correction rate analysis.
     */
    @Query("SELECT * FROM category_labels ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentLabels(limit: Int): List<CategoryLabel>

    // ==================== GLOBAL SYNC QUERIES ====================

    /**
     * Get confirmed labels that haven't been uploaded to global yet.
     */
    @Query("""
        SELECT * FROM category_labels 
        WHERE userConfirmed = 1 
        AND uploadedToGlobal = 0 
        AND labelSource != 'global_import'
    """)
    suspend fun getLabelsForGlobalUpload(): List<CategoryLabel>

    /**
     * Mark a label as uploaded to global.
     */
    @Query("UPDATE category_labels SET uploadedToGlobal = 1 WHERE id = :id")
    suspend fun markAsUploadedToGlobal(id: Int)

    /**
     * Get count of labels pending global upload.
     */
    @Query("""
        SELECT COUNT(*) FROM category_labels 
        WHERE userConfirmed = 1 
        AND uploadedToGlobal = 0 
        AND labelSource != 'global_import'
    """)
    suspend fun getPendingGlobalUploadCount(): Int

    /**
     * Get labels that came from global import (for training stats).
     */
    @Query("SELECT COUNT(*) FROM category_labels WHERE labelSource = 'global_import'")
    suspend fun getGlobalImportCount(): Int
}

/**
 * Data class for category distribution query result.
 */
data class CategoryDistribution(
    val categoryId: String,
    val categoryName: String,
    val count: Int
)

