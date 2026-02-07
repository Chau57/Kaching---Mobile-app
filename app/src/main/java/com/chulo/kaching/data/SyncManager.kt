package com.chulo.kaching.data

import android.annotation.SuppressLint
import android.util.Log
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.InternalSerializationApi

// DTO for remote transactions - MUST match Supabase schema EXACTLY
// Defined at package level for proper Kotlin serialization support
@SuppressLint("UnsafeOptInUsageError")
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

@SuppressLint("UnsafeOptInUsageError")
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

@SuppressLint("UnsafeOptInUsageError")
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

// DTO for syncing pending transactions to Supabase
@SuppressLint("UnsafeOptInUsageError")
@Serializable
data class SyncRemotePendingTransaction(
    val id: Long? = null, // Supabase int8 - auto-generated
    @SerialName("user_id") val userId: String,
    val amount: Long,
    val content: String,
    val category: String,
    val timestamp: Long,
    val source: String,
    @SerialName("raw_body") val rawBody: String? = null,
    @SerialName("is_expense") val isExpense: Boolean,
    @SerialName("detected_at") val detectedAt: Long,
    @SerialName("updated_at") val updatedAt: Long
)

/**
 * Manages synchronization between local Room DB and Supabase.
 */
@OptIn(InternalSerializationApi::class)
class SyncManager(
    private val database: AppDatabase,
    private val authRepository: AuthRepository
) {
    private val supabase = SupabaseModule.client

    suspend fun syncTransactions(context: android.content.Context) = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: return@withContext
        val dao = database.transactionDao()
        
        val sharedPrefs = context.getSharedPreferences("kaching_sync", android.content.Context.MODE_PRIVATE)
        val lastSyncTime = sharedPrefs.getLong("last_sync_time", 0L)
        val currentSyncTime = System.currentTimeMillis()

        // PUSH local changes
        val localTransactions = dao.getUnsyncedTransactions(userId, lastSyncTime)

        localTransactions.forEach { local ->
            try {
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
                } else {
                    val remoteIdValue = local.remoteId.toLongOrNull() ?: return@forEach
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
                }
            } catch (e: Exception) {
                Log.e("Sync", "Failed to push transaction ${local.id}: ${e.message}")
            }
        }

        // PULL remote changes
        try {
            val remoteTransactions = if (lastSyncTime == 0L) {
                supabase.from("transactions")
                    .select(columns = Columns.ALL) {
                        filter { eq("user_id", userId) }
                    }.decodeList<SyncRemoteTransaction>()
            } else {
                supabase.from("transactions")
                    .select(columns = Columns.ALL) {
                        filter {
                            eq("user_id", userId)
                            gte("timestamp", lastSyncTime)
                        }
                    }.decodeList<SyncRemoteTransaction>()
            }

            remoteTransactions.forEach { remote ->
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
                            rawBody = null,
                            isExpense = remote.isExpense,
                            remoteId = remoteIdStr,
                            userId = userId,
                            updatedAt = remote.timestamp,
                            isDeleted = false,
                            walletType = try { WalletType.valueOf(remote.walletType ?: "CASH") } catch (_: Exception) { WalletType.CASH }
                        )
                    )
                } else if (remote.timestamp > existing.timestamp) {
                    dao.update(
                        existing.copy(
                            amount = remote.amount,
                            content = remote.content,
                            category = remote.category,
                            timestamp = remote.timestamp,
                            source = TransactionSource.valueOf(remote.source),
                            isExpense = remote.isExpense,
                            remoteId = remoteIdStr,
                            walletType = try { WalletType.valueOf(remote.walletType ?: "CASH") } catch (_: Exception) { WalletType.CASH }
                        )
                    )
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
    suspend fun syncBudgets() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: run {
            Log.w("Sync", "syncBudgets aborted: No effective user ID")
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
        val userId = authRepository.effectiveUserId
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

    // Custom Category feature removed.

    /**
     * Sync pending transactions between local and Supabase.
     * This ensures pending transactions are persisted across app sessions.
     */
    suspend fun syncPendingTransactions() = withContext(Dispatchers.IO) {
        val userId = authRepository.effectiveUserId ?: run {
            Log.w("Sync", "syncPendingTransactions aborted: No effective user ID")
            return@withContext
        }

        val pendingDao = database.pendingTransactionDao()

        Log.d("Sync", "=== SYNCING PENDING TRANSACTIONS === userId=$userId")

        try {
            // 1. PULL remote pending transactions
            val remotePending = supabase.from("pending_transactions")
                .select(columns = Columns.ALL) {
                    filter {
                        eq("user_id", userId)
                    }
                }.decodeList<SyncRemotePendingTransaction>()

            Log.d("Sync", "Pulled ${remotePending.size} pending transactions from Supabase")

            // Get local pending transactions
            val localPending = pendingDao.getAllForUser(userId)
            val localIds = localPending.map { it.id }.toSet()

            // Insert remote pending transactions that don't exist locally
            remotePending.forEach { remote ->
                val remoteId = remote.id?.toInt() ?: return@forEach
                if (remoteId !in localIds) {
                    // Insert with same ID to maintain consistency
                    val local = PendingTransaction(
                        id = remoteId,
                        amount = remote.amount,
                        content = remote.content,
                        category = remote.category,
                        timestamp = remote.timestamp,
                        source = try { TransactionSource.valueOf(remote.source) } catch (e: Exception) { TransactionSource.SMS },
                        rawBody = remote.rawBody,
                        isExpense = remote.isExpense,
                        userId = remote.userId,
                        detectedAt = remote.detectedAt
                    )
                    pendingDao.insert(local)
                    Log.d("Sync", "Inserted pending transaction from remote id=$remoteId")
                }
            }

            // 2. PUSH local pending transactions that aren't on remote
            val remoteIds = remotePending.mapNotNull { it.id?.toInt() }.toSet()
            localPending.forEach { local ->
                if (local.id !in remoteIds) {
                    val remote = SyncRemotePendingTransaction(
                        id = local.id.toLong(),
                        userId = userId,
                        amount = local.amount,
                        content = local.content,
                        category = local.category,
                        timestamp = local.timestamp,
                        source = local.source.name,
                        rawBody = local.rawBody,
                        isExpense = local.isExpense,
                        detectedAt = local.detectedAt,
                        updatedAt = System.currentTimeMillis()
                    )
                    try {
                        supabase.from("pending_transactions").upsert(remote)
                        Log.d("Sync", "Pushed pending transaction id=${local.id}")
                    } catch (e: Exception) {
                        Log.e("Sync", "Failed to push pending transaction ${local.id}", e)
                    }
                }
            }

            Log.d("Sync", "Pending transactions sync complete")
        } catch (e: Exception) {
            Log.e("Sync", "Failed to sync pending transactions", e)
        }
    }
}

