package com.chulo.kaching.data

/**
 * Data class for category totals used in analytics.
 */
data class CategoryTotal(
    val category: String,
    val total: Long,
    val count: Int
)
