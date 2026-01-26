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

    @TypeConverter
    fun fromWalletType(type: WalletType): String {
        return type.name
    }

    @TypeConverter
    fun toWalletType(value: String): WalletType {
        return try {
            WalletType.valueOf(value)
        } catch (e: IllegalArgumentException) {
            WalletType.CASH // Default fallback
        }
    }
}
