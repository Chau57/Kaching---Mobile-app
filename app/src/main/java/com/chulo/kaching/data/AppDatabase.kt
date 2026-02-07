package com.chulo.kaching.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

/**
 * Room database for Kaching app.
 * Contains Transaction entity, CategoryLabel for ML training, and Budget for spending limits.
 */
@Database(
    entities = [Transaction::class, CategoryLabel::class, Budget::class, PendingTransaction::class, UserProfile::class, CustomCategory::class],
    version = 10,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryLabelDao(): CategoryLabelDao
    abstract fun budgetDao(): BudgetDao
    abstract fun pendingTransactionDao(): PendingTransactionDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun customCategoryDao(): CustomCategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        
        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "kaching_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
