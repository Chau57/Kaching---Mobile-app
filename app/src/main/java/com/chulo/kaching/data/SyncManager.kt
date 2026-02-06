package com.chulo.kaching.data

import android.util.Log
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// DTO for remote transactions - MUST match Supabase schema EXACTLY
// Defined at package level for proper Kotlin serialization support
@Serializable
data class SyncRemoteTransaction(
    val id: Long? = null, // Supabase int8 - auto-generated
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val content: String,
    val category: String,
    val timestamp: Long,
    val source: String,
    @SerialName("is_expense") val isExpense: Boolean,
    @SerialName("wallet_type") val walletType: String? = "CASH"
    // NOTE: raw_body, updated_at, is_deleted do NOT exist in Supabase
)

@Serializable
data class SyncRemoteCategoryLabel(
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
data class SyncGlobalTrainingLabel(
    val id: Long? = null,
    @SerialName("user_id") val userId: String? = null,
    @SerialName("input_text") val inputText: String,
    @SerialName("category_id") val categoryId: String,
    @SerialName("category_name") val categoryName: String,
    @SerialName("label_source") val labelSource: String,
    @SerialName("gemini_confidence") val geminiConfidence: Float?,
    val timestamp: Long,
    @SerialName("created_at") val createdAt: String? = null
)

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

    @Serializable
    data class RemoteCustomCategory(
        val id: String,
        @SerialName("user_id") val userId: String,
        val name: String,
        @SerialName("icon_res_id") val iconResId: Int = 0,
        @SerialName("icon_emoji") val iconEmoji: String? = null,
        @SerialName("is_expense") val isExpense: Boolean,
        @SerialName("parent_group") val parentGroup: String? = null,
        @SerialName("color_hex") val colorHex: String = "#9E9E9E",
        @SerialName("created_at") val createdAt: Long,
        @SerialName("is_deleted") val isDeleted: Boolean = false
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
        val userId = authRepository.currentUserId ?: run {
            Log.w("Sync", "syncTransactions aborted: No current user ID")
            return@withContext
        }
        val dao = database.transactionDao()
        
        val sharedPrefs = context.getSharedPreferences("kaching_sync", android.content.Context.MODE_PRIVATE)
        val lastSyncTime = sharedPrefs.getLong("last_sync_time", 0L)
        val currentSyncTime = System.currentTimeMillis()

        Log.d("Sync", "=== STARTING SYNC === userId=$userId, lastSyncTime=$lastSyncTime")

        // 1. PUSH local changes
        // DAO signature: getUnsyncedTransactions(userId: String, lastSyncTime: Long)
        val localTransactions = dao.getUnsyncedTransactions(userId, lastSyncTime)
        Log.d("Sync", "Found ${localTransactions.size} local transactions to push")
        
        localTransactions.forEach { local ->
            try {
                // If remoteId exists, it's an update, otherwise insert
                if (local.remoteId == null) {
                    val remote = SyncRemoteTransaction(
                        userId = userId,
                        amount = local.amount,
                        content = local.content,
                        category = local.category,
                        timestamp = local.timestamp,
                        source = local.source.name,
                        isExpense = local.isExpense,
                        walletType = local.walletType.name
                    )
                    val result = supabase.from("transactions").insert(remote) {
                        select()
                    }.decodeSingle<SyncRemoteTransaction>()
                    dao.update(local.copy(remoteId = result.id.toString()))
                    Log.d("Sync", "Pushed new transaction, got remoteId=${result.id}")
                } else {
                    // Update existing
                    val remoteIdValue = local.remoteId?.toLongOrNull() ?: return@forEach
                    // IMPORTANT: Set id=null so it's NOT included in the JSON body.
                    // The row is identified by the filter, and we can't update the IDENTITY column.
                    val remote = SyncRemoteTransaction(
                        id = null,
                        userId = userId,
                        amount = local.amount,
                        content = local.content,
                        category = local.category,
                        timestamp = local.timestamp,
                        source = local.source.name,
                        isExpense = local.isExpense,
                        walletType = local.walletType.name
                    )
                    supabase.from("transactions").update(remote) {
                        filter { eq("id", remoteIdValue) }
                    }
                    Log.d("Sync", "Updated remote transaction id=$remoteIdValue")
                }
            } catch (e: Exception) {
                Log.e("Sync", "Failed to push transaction ${local.id}", e)
            }
        }

        // 2. PULL remote changes
        try {
            val remoteTransactions = if (lastSyncTime == 0L) {
                // First sync - get ALL transactions for this user
                supabase.from("transactions")
                    .select(columns = Columns.ALL) {
                        filter {
                            eq("user_id", userId)
                        }
                    }.decodeList<SyncRemoteTransaction>()
            } else {
                // Incremental sync - only get newer transactions
                supabase.from("transactions")
                    .select(columns = Columns.ALL) {
                        filter {
                            eq("user_id", userId)
                            // Use timestamp because updated_at doesn't exist in Supabase schema
                            gte("timestamp", lastSyncTime) 
                        }
                    }.decodeList<SyncRemoteTransaction>()
            }

            Log.d("Sync", "Pulled ${remoteTransactions.size} transactions from Supabase")

            remoteTransactions.forEach { remote ->
                // remote.id is Long, but local DB uses String for remoteId.
                val remoteIdStr = remote.id?.toString() ?: return@forEach
                
                val existing = dao.getTransactionByRemoteId(remoteIdStr)
                if (existing == null) {
                    dao.insert(
                        Transaction(
                            amount = remote.amount,
                            content = remote.content,
                            category = remote.category,
                            timestamp = remote.timestamp,
                            source = TransactionSource.valueOf(remote.source),
                            rawBody = null, // Not synced from cloud
                            isExpense = remote.isExpense,
                            remoteId = remoteIdStr,
                            userId = userId,
                            updatedAt = remote.timestamp, // Use timestamp as fallback
                            isDeleted = false,
                            walletType = try { WalletType.valueOf(remote.walletType ?: "CASH") } catch (e: Exception) { WalletType.CASH }
                        )
                    )
                    Log.d("Sync", "Inserted remote transaction id=$remoteIdStr")
                } else {
                    // Update local if remote timestamp is newer
                    if (remote.timestamp > existing.timestamp) {
                        dao.update(
                            existing.copy(
                                amount = remote.amount,
                                content = remote.content,
                                category = remote.category,
                                timestamp = remote.timestamp,
                                source = TransactionSource.valueOf(remote.source),
                                isExpense = remote.isExpense,
                                remoteId = remoteIdStr,
                                walletType = try { WalletType.valueOf(remote.walletType ?: "CASH") } catch (e: Exception) { WalletType.CASH }
                            )
                        )
                        Log.d("Sync", "Updated local transaction from remote id=$remoteIdStr")
                    }
                }
            }
            
            // Save sync time
            sharedPrefs.edit().putLong("last_sync_time", currentSyncTime).apply()
            
        } catch (e: Exception) {
            Log.e("Sync", "Failed to pull transactions", e)
        }
    }

    /**
     * Sync budgets between local and Supabase.
     */
    suspend fun syncBudgets(context: android.content.Context) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: run {
            Log.w("Sync", "syncBudgets aborted: No current user ID")
            return@withContext
        }

        val budgetDao = database.budgetDao()

        Log.d("Sync", "=== SYNCING BUDGETS === userId=$userId")

        // 1. PUSH unsynced budgets to Supabase
        val unsyncedBudgets = budgetDao.getUnsyncedBudgets(userId)
        Log.d("Sync", "Found ${unsyncedBudgets.size} unsynced budgets to push")

        unsyncedBudgets.forEach { budget ->
            try {
                val remoteBudget = RemoteBudget(
                    id = budget.id,
                    userId = budget.userId,
                    amount = budget.amount,
                    category = budget.category,
                    monthYear = budget.monthYear
                )

                supabase.from("budgets").upsert(remoteBudget)
                budgetDao.markAsSynced(budget.id)
                Log.d("Sync", "Pushed budget: ${budget.category} for ${budget.monthYear}")
            } catch (e: Exception) {
                Log.e("Sync", "Failed to push budget ${budget.id}", e)
            }
        }

        // 2. PULL budgets from Supabase
        try {
            val remoteBudgets = supabase.from("budgets")
                .select {
                    filter { eq("user_id", userId) }
                }
                .decodeList<RemoteBudget>()

            Log.d("Sync", "Pulled ${remoteBudgets.size} budgets from Supabase")

            remoteBudgets.forEach { remote ->
                val existingLocal = budgetDao.getBudgetById(remote.id)

                if (existingLocal == null) {
                    // Insert from cloud
                    val localBudget = Budget(
                        id = remote.id,
                        userId = remote.userId,
                        amount = remote.amount,
                        category = remote.category,
                        monthYear = remote.monthYear,
                        isSynced = true
                    )
                    budgetDao.insertBudget(localBudget)
                    Log.d("Sync", "Inserted budget from cloud: ${remote.category}")
                } else if (existingLocal.isSynced) {
                    // Update from cloud if local is already synced
                    budgetDao.insertBudget(existingLocal.copy(
                        amount = remote.amount,
                        isSynced = true
                    ))
                }
            }
        } catch (e: Exception) {
            Log.e("Sync", "Failed to pull budgets", e)
        }
    }

    /**
     * Sync global training labels for ML model training.
     * - Push confirmed local labels to global_training_labels table
     * - Pull global labels to enrich local training data
     */
    suspend fun syncGlobalLabels() = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId
        val dao = database.categoryLabelDao()
        
        Log.d("Sync", "=== SYNCING GLOBAL LABELS ===")

        // PUSH confirmed valid labels that haven't been uploaded yet
        val labelsToUpload = dao.getLabelsForGlobalUpload()
        Log.d("Sync", "Found ${labelsToUpload.size} labels to upload to global")

        labelsToUpload.forEach { label ->
            // Only push high-quality labels
            if (!shouldUploadToGlobal(label)) return@forEach

            try {
                val global = SyncGlobalTrainingLabel(
                    id = null, // Let Supabase generate
                    userId = userId,
                    inputText = label.inputText,
                    categoryId = label.categoryId,
                    categoryName = label.categoryName,
                    labelSource = label.labelSource,
                    geminiConfidence = label.geminiConfidence,
                    timestamp = label.timestamp
                )
                supabase.from("global_training_labels").insert(global)

                // Mark as uploaded
                dao.markAsUploadedToGlobal(label.id)
                Log.d("Sync", "Pushed label to global: ${label.categoryId} - ${label.inputText.take(30)}")
            } catch (e: Exception) {
                // Mark as uploaded even on duplicate to avoid retrying
                if (e.message.orEmpty().contains("duplicate", ignoreCase = true)) {
                    dao.markAsUploadedToGlobal(label.id)
                } else {
                    Log.e("Sync", "Failed to push global label", e)
                }
            }
        }
        
        // PULL global labels to improve local model training
        try {
            val globalLabels = supabase.from("global_training_labels")
                .select()
                .decodeList<SyncGlobalTrainingLabel>()

            Log.d("Sync", "Pulled ${globalLabels.size} global labels for training")

            var insertedCount = 0
            globalLabels.forEach { global ->
                // Skip if we already have this exact label
                if (dao.getLabelByInputText(global.inputText) == null) {
                    dao.insert(CategoryLabel(
                        inputText = global.inputText,
                        categoryId = global.categoryId,
                        categoryName = global.categoryName,
                        labelSource = "global_import",
                        geminiConfidence = global.geminiConfidence,
                        userConfirmed = true, // Global labels are pre-confirmed
                        timestamp = global.timestamp,
                        userId = "system", // Mark as system/global data
                        uploadedToGlobal = true // Already in global, no need to re-upload
                    ))
                    insertedCount++
                }
            }
            Log.d("Sync", "Inserted $insertedCount new global labels for local training")
        } catch (e: Exception) {
            Log.e("Sync", "Failed to pull global labels", e)
        }
    }

    /**
     * Determines if a label should be uploaded to the global training set.
     * Only high-quality, validated labels should be shared.
     */
    private fun shouldUploadToGlobal(label: CategoryLabel): Boolean {
        // Must be user confirmed
        if (!label.userConfirmed) return false

        // Skip if already uploaded
        if (label.uploadedToGlobal) return false

        // Skip global imports (don't re-upload)
        if (label.labelSource == "global_import") return false

        // Text must be meaningful (3-50 chars for clean training data)
        if (label.inputText.length < 3 || label.inputText.length > 50) return false

        // Only from trusted sources
        val trustedSources = listOf("manual", "user_correction", "gemini")
        if (label.labelSource !in trustedSources) return false

        // If from Gemini, require high confidence that was confirmed
        if (label.labelSource == "gemini") {
            val confidence = label.geminiConfidence ?: 0f
            if (confidence < 0.8f) return false
        }

        return true
    }

    /**
     * Sync custom categories between local Room and Supabase.
     */
    suspend fun syncCustomCategories(context: android.content.Context) = withContext(Dispatchers.IO) {
        val userId = authRepository.currentUserId ?: return@withContext
        val dao = database.customCategoryDao()

        // 1. PUSH local custom categories to Supabase
        try {
            val localCategories = dao.getAllSync()
            localCategories.forEach { local ->
                try {
                    val remote = RemoteCustomCategory(
                        id = local.id,
                        userId = userId,
                        name = local.name,
                        iconResId = local.iconResId,
                        iconEmoji = local.iconEmoji,
                        isExpense = local.isExpense,
                        parentGroup = local.parentGroup,
                        colorHex = local.colorHex,
                        createdAt = local.createdAt,
                        isDeleted = local.isDeleted
                    )
                    supabase.from("custom_categories").upsert(remote)
                } catch (e: Exception) {
                    Log.e("Sync", "Failed to push custom category ${local.id}", e)
                }
            }
        } catch (e: Exception) {
            Log.e("Sync", "Failed to get local custom categories", e)
        }

        // 2. PULL remote custom categories
        try {
            val remoteCategories = supabase.from("custom_categories")
                .select(columns = Columns.ALL) {
                    filter { eq("user_id", userId) }
                }.decodeList<RemoteCustomCategory>()

            remoteCategories.forEach { remote ->
                val existing = dao.getByIdSync(remote.id)
                if (existing == null) {
                    dao.insert(
                        CustomCategory(
                            id = remote.id,
                            name = remote.name,
                            iconResId = remote.iconResId,
                            iconEmoji = remote.iconEmoji,
                            isExpense = remote.isExpense,
                            parentGroup = remote.parentGroup,
                            colorHex = remote.colorHex,
                            createdAt = remote.createdAt,
                            userId = userId,
                            isDeleted = remote.isDeleted
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Log.e("Sync", "Failed to pull custom categories", e)
        }
    }
}

