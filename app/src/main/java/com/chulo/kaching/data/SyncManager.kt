package com.chulo.kaching.data

import android.util.Log
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Manages synchronization between local Room DB and Supabase.
 * Strategy: Last-Write-Wins based on updatedAt.
 */
class SyncManager(
    private val database: AppDatabase,
    private val authRepository: AuthRepository
) {
    private val supabase = SupabaseModule.client

    // DTOs for Remote Data to handle serialization mismatches if any, 
    // or direct usage of Entities if annotations allow.
    // For simplicity, we assume we map Entities to DTOs or modify Entities to be Serializable.
    // Here we define lightweight DTOs for Supabase interaction.

    @Serializable
    data class RemoteTransaction(
        val id: String? = null, // Supabase UUID
        @SerialName("user_id") val userId: String,
        val amount: Long,
        val content: String,
        val category: String,
        val timestamp: Long,
        val source: String, // String representation of enum
        @SerialName("raw_body") val rawBody: String?,
        @SerialName("is_expense") val isExpense: Boolean,
        @SerialName("updated_at") val updatedAt: Long,
        @SerialName("is_deleted") val isDeleted: Boolean
    )

    @Serializable
    data class RemoteCategoryLabel(
        val id: String? = null,
        @SerialName("user_id") val userId: String,
        @SerialName("input_text") val inputText: String,
        @SerialName("category_id") val categoryId: String,
        @SerialName("category_name") val categoryName: String,
        @SerialName("label_source") val labelSource: String,
        @SerialName("gemini_confidence") val geminiConfidence: Float?,
        @SerialName("user_confirmed") val userConfirmed: Boolean,
        val timestamp: Long,
        @SerialName("updated_at") val updatedAt: Long,
        @SerialName("is_deleted") val isDeleted: Boolean
    )

    @Serializable
    data class GlobalTrainingLabel(
        @SerialName("input_text") val inputText: String,
        @SerialName("category_id") val categoryId: String,
        @SerialName("category_name") val categoryName: String,
        @SerialName("label_source") val labelSource: String,
        @SerialName("gemini_confidence") val geminiConfidence: Float?,
        val timestamp: Long
    )

    private val prefs = database.openHelper.writableDatabase.path?.let { 
        // Hacky way to get context or just pass it? 
        // Pass context in constructor is better.
    }

    // Optimization: We need context for SharedPrefs. 
    // I will use a simple property var for now or we update constructor.
    // Changing constructor signature requires updating KachingApplication.
    // Let's assume we update KachingApplication too.

    suspend fun syncTransactions(context: android.content.Context) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        val dao = database.transactionDao()
        
        val sharedPrefs = context.getSharedPreferences("kaching_sync", android.content.Context.MODE_PRIVATE)
        val lastSyncTime = sharedPrefs.getLong("last_sync_time", 0L)
        val currentSyncTime = System.currentTimeMillis()

        // 1. PUSH local changes
        val localTransactions = dao.getUnsyncedTransactions(lastSyncTime)
        
        localTransactions.forEach { local ->
            try {
                // If remoteId exists, it's an update, otherwise insert
                if (local.remoteId == null) {
                    val remote = RemoteTransaction(
                        userId = userId,
                        amount = local.amount,
                        content = local.content,
                        category = local.category,
                        timestamp = local.timestamp,
                        source = local.source.name,
                        rawBody = local.rawBody,
                        isExpense = local.isExpense,
                        updatedAt = local.updatedAt,
                        isDeleted = local.isDeleted
                    )
                    val result = supabase.from("transactions").insert(remote) {
                        select()
                    }.decodeSingle<RemoteTransaction>()
                    dao.update(local.copy(remoteId = result.id))
                } else {
                    // Update
                     val remote = RemoteTransaction(
                        id = local.remoteId,
                        userId = userId,
                        amount = local.amount,
                        content = local.content,
                        category = local.category,
                        timestamp = local.timestamp,
                        source = local.source.name,
                        rawBody = local.rawBody,
                        isExpense = local.isExpense,
                        updatedAt = local.updatedAt,
                        isDeleted = local.isDeleted
                    )
                    supabase.from("transactions").update(remote) {
                        filter { eq("id", local.remoteId) }
                    }
                }
            } catch (e: Exception) {
                Log.e("Sync", "Failed to push transaction ${local.id}", e)
            }
        }

        // 2. PULL remote changes
        try {
            val remoteTransactions = supabase.from("transactions")
                .select(columns = Columns.ALL) {
                    filter {
                        eq("user_id", userId)
                        gt("updated_at", lastSyncTime) // Only get newer
                    }
                }.decodeList<RemoteTransaction>()

            remoteTransactions.forEach { remote ->
                val existing = dao.getTransactionByRemoteId(remote.id!!)
                if (existing == null) {
                    dao.insert(
                        Transaction(
                            amount = remote.amount,
                            content = remote.content,
                            category = remote.category,
                            timestamp = remote.timestamp,
                            source = TransactionSource.valueOf(remote.source),
                            rawBody = remote.rawBody,
                            isExpense = remote.isExpense,
                            remoteId = remote.id,
                            userId = userId,
                            updatedAt = remote.updatedAt,
                            isDeleted = remote.isDeleted
                        )
                    )
                } else {
                    // Remote wins if newer
                    if (remote.updatedAt > existing.updatedAt) {
                        dao.update(
                            existing.copy(
                                amount = remote.amount,
                                content = remote.content,
                                category = remote.category,
                                timestamp = remote.timestamp,
                                source = TransactionSource.valueOf(remote.source),
                                rawBody = remote.rawBody,
                                isExpense = remote.isExpense,
                                updatedAt = remote.updatedAt,
                                isDeleted = remote.isDeleted
                            )
                        )
                    }
                }
            }
            
            // Save sync time
            sharedPrefs.edit().putLong("last_sync_time", currentSyncTime).apply()
            
        } catch (e: Exception) {
            Log.e("Sync", "Failed to pull transactions", e)
        }
    }

    suspend fun syncGlobalLabels() = withContext(Dispatchers.IO) {
        val dao = database.categoryLabelDao()
        
        // PUSH confirmed valid labels to global table
        val confirmedLabels = dao.getConfirmedLabelsSync() // Need to add query
        confirmedLabels.forEach { label ->
             // We generally should have a flag 'uploadedToGlobal' to avoid duplicates
             // For now, simple attempt
             try {
                 val global = GlobalTrainingLabel(
                     inputText = label.inputText,
                     categoryId = label.categoryId,
                     categoryName = label.categoryName,
                     labelSource = label.labelSource,
                     geminiConfidence = label.geminiConfidence,
                     timestamp = label.timestamp
                 )
                 supabase.from("global_training_labels").insert(global)
             } catch (e: Exception) {
                 // Ignore if duplicate or failure
             }
        }
        
        // PULL global labels to improve local model
        try {
            val globalLabels = supabase.from("global_training_labels")
                .select().decodeList<GlobalTrainingLabel>()
            
            globalLabels.forEach { global ->
                // Check if we already have this label (by content + category)
                // or just insert as training data. 
                // Need a way to distinguish 'my data' vs 'training data'.
                // Perhaps CategoryLabel needs 'isGlobal' flag or similar, 
                // OR we just mix them in for the TFLite trainer to consume.
                
                // For safety: Check duplication by inputText
                if (dao.getLabelByInputText(global.inputText) == null) {
                    dao.insert(CategoryLabel(
                        inputText = global.inputText,
                        categoryId = global.categoryId,
                        categoryName = global.categoryName,
                        labelSource = "global_import",
                        geminiConfidence = global.geminiConfidence,
                        userConfirmed = true,
                        timestamp = global.timestamp,
                        userId = "system" // or null
                    ))
                }
            }
        } catch(e: Exception) {
            Log.e("Sync", "Failed global sync", e)
        }
    }
}
