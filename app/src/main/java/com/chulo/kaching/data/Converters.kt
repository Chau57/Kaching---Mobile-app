package com.chulo.kaching.data

import androidx.room.TypeConverter

/**
 * Type converters for Room database.
 * Converts TransactionSource enum to/from String.
 */
class Converters {
    
    @TypeConverter
    fun fromTransactionSource(source: TransactionSource): String {
        return source.name
    }
    
    @TypeConverter
    fun toTransactionSource(value: String): TransactionSource {
        return TransactionSource.valueOf(value)
    }
}
