package com.chulo.kaching.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for CustomCategory entity.
 */
@Dao
interface CustomCategoryDao {

    @Query("SELECT * FROM custom_categories WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getAll(): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getAllSync(): List<CustomCategory>

    @Query("SELECT * FROM custom_categories WHERE isExpense = 1 AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getExpenseCategories(): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories WHERE isExpense = 0 AND isDeleted = 0 ORDER BY createdAt DESC")
    fun getIncomeCategories(): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories WHERE parentGroup = :group AND isDeleted = 0")
    fun getByParentGroup(group: String): Flow<List<CustomCategory>>

    @Query("SELECT * FROM custom_categories WHERE id = :id")
    suspend fun getById(id: String): CustomCategory?

    @Query("SELECT * FROM custom_categories WHERE id = :id")
    fun getByIdSync(id: String): CustomCategory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CustomCategory)

    @Update
    suspend fun update(category: CustomCategory)

    @Query("UPDATE custom_categories SET isDeleted = 1 WHERE id = :id")
    suspend fun softDelete(id: String)

    @Delete
    suspend fun delete(category: CustomCategory)

    @Query("SELECT COUNT(*) FROM custom_categories WHERE isDeleted = 0")
    suspend fun getCount(): Int
}
