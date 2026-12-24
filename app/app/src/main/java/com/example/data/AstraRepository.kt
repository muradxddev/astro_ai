package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AstraRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to access ASTRO cloud sync.")

    private fun userCol(uid: String, name: String) =
        db.collection("users").document(uid).collection(name)

    private fun <T> observeSafe(
        path: String,
        uid: String,
        source: Flow<T>,
    ): Flow<T> = source.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    // ---- Conversations & Messages ----

    fun observeConversations(): Flow<List<ConversationRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/conversations"
        val query = userCol(uid, "conversations")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ConversationRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.pinned }
            }
        emitAll(observeSafe(path, uid, query))
    }

    fun observeMessages(conversationId: String): Flow<List<ChatMessageRecord>> = flow {
        val uid = requireUserId()
        require(conversationId.isNotBlank())
        val path = "users/$uid/conversations/$conversationId/messages"
        val query = userCol(uid, "conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    ChatMessageRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun createConversation(title: String, mode: AiMode): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/conversations"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "conversations").document()
            docPath = ref.path
            val safeTitle = title.trim().ifBlank { "New Conversation" }.take(120)
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "mode" to mode.name,
                    "pinned" to false,
                    "lastMessage" to "",
                    "messageCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateConversationMeta(
        conversationId: String,
        title: String? = null,
        mode: AiMode? = null,
        pinned: Boolean? = null,
        lastMessage: String? = null,
        messageCount: Long? = null,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "conversations").document(conversationId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            title?.let { updates["title"] = it.trim().ifBlank { "Conversation" }.take(120) }
            mode?.let { updates["mode"] = it.name }
            pinned?.let { updates["pinned"] = it }
            lastMessage?.let { updates["lastMessage"] = it.take(500) }
            messageCount?.let { updates["messageCount"] = it.coerceAtLeast(0L) }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = userCol(uid, "conversations").document(conversationId)
            docPath = convRef.path
            val messages = convRef.collection("messages").get().await()
            for (doc in messages.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        conversationId: String,
        role: String,
        text: String,
        mode: AiMode,
        modelUsed: String,
        hasImage: Boolean = false,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val msgRef = userCol(uid, "conversations")
                .document(conversationId)
                .collection("messages")
                .document()
            docPath = msgRef.path
            val safeText = text.trim().ifEmpty { "(empty)" }.take(20000)
            msgRef.set(
                mapOf(
                    "userId" to uid,
                    "role" to if (role == "model") "model" else "user",
                    "text" to safeText,
                    "mode" to mode.name.take(40),
                    "modelUsed" to modelUsed.take(80),
                    "hasImage" to hasImage,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(msgRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessageText(
        conversationId: String,
        messageId: String,
        newText: String,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/conversations/$conversationId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val msgRef = userCol(uid, "conversations")
                .document(conversationId)
                .collection("messages")
                .document(messageId)
            docPath = msgRef.path
            msgRef.update(
                mapOf(
                    "text" to newText.trim().take(20000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // ---- Memories ----

    fun observeMemories(): Flow<List<MemoryEntryRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/memories"
        val query = userCol(uid, "memories")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    MemoryEntryRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun addMemory(
        title: String,
        content: String,
        category: MemoryCategory,
        importance: Int,
        privateEntry: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/memories"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "memories").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.trim().ifBlank { "Memory" }.take(120),
                    "content" to content.trim().ifBlank { "Note" }.take(2000),
                    "category" to category.name,
                    "importance" to importance.coerceIn(1, 5).toLong(),
                    "privateEntry" to privateEntry,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        title: String,
        content: String,
        category: MemoryCategory,
        importance: Int,
        privateEntry: Boolean,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "memories").document(memoryId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to title.trim().ifBlank { "Memory" }.take(120),
                    "content" to content.trim().ifBlank { "Note" }.take(2000),
                    "category" to category.name,
                    "importance" to importance.coerceIn(1, 5).toLong(),
                    "privateEntry" to privateEntry,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "memories").document(memoryId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/memories"
        return try {
            val uid = requireUserId()
            val col = userCol(uid, "memories")
            docPath = col.path
            val snap = col.get().await()
            for (doc in snap.documents) {
                doc.reference.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Agent Tasks ----

    fun observeAgentTasks(): Flow<List<AgentTaskRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/agentTasks"
        val query = userCol(uid, "agentTasks")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    AgentTaskRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun createAgentTask(
        goal: String,
        status: AgentStatus,
        summary: String,
        steps: List<AgentStepItem>,
        logs: List<String>,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/agentTasks"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "agentTasks").document()
            docPath = ref.path
            val stepMaps = steps.take(15).map {
                mapOf(
                    "stepTitle" to it.stepTitle.take(200),
                    "tool" to it.tool.take(60),
                    "status" to it.status.take(30),
                    "requiresApproval" to it.requiresApproval,
                    "detail" to it.detail.take(400),
                )
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "goal" to goal.trim().ifBlank { "Task" }.take(500),
                    "status" to status.name,
                    "summary" to summary.take(2000),
                    "steps" to stepMaps,
                    "logs" to logs.take(40).map { it.take(300) },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAgentTask(
        taskId: String,
        status: AgentStatus,
        summary: String,
        steps: List<AgentStepItem>,
        logs: List<String>,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/agentTasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "agentTasks").document(taskId)
            docPath = ref.path
            val stepMaps = steps.take(15).map {
                mapOf(
                    "stepTitle" to it.stepTitle.take(200),
                    "tool" to it.tool.take(60),
                    "status" to it.status.take(30),
                    "requiresApproval" to it.requiresApproval,
                    "detail" to it.detail.take(400),
                )
            }
            ref.update(
                mapOf(
                    "status" to status.name,
                    "summary" to summary.take(2000),
                    "steps" to stepMaps,
                    "logs" to logs.take(40).map { it.take(300) },
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAgentTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/agentTasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "agentTasks").document(taskId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Video Projects ----

    fun observeVideoProjects(): Flow<List<VideoProjectRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/videoProjects"
        val query = userCol(uid, "videoProjects")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    VideoProjectRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun saveVideoProject(
        existingId: String?,
        title: String,
        mode: VideoMode,
        prompt: String,
        script: String,
        aspectRatio: String,
        durationSec: Int,
        visualStyle: String,
        language: String,
        voiceover: String,
        subtitlesEnabled: Boolean,
        status: String,
        scenes: List<VideoSceneItem>,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videoProjects"
        return try {
            val uid = requireUserId()
            val col = userCol(uid, "videoProjects")
            val safeAspect = if (aspectRatio in listOf("9:16", "16:9", "1:1")) aspectRatio else "9:16"
            val safeStatus = if (status in listOf("DRAFT", "SCRIPT_READY", "QUEUED_FOR_RENDER")) status else "DRAFT"
            val sceneMaps = scenes.take(20).mapIndexed { index, sc ->
                mapOf(
                    "sceneNumber" to (index + 1),
                    "visualPrompt" to sc.visualPrompt.take(500),
                    "narration" to sc.narration.take(500),
                    "cameraMove" to sc.cameraMove.take(80),
                    "durationSec" to sc.durationSec.coerceIn(1, 300),
                )
            }
            if (existingId.isNullOrBlank()) {
                val ref = col.document()
                docPath = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().ifBlank { "Untitled Video" }.take(140),
                        "mode" to mode.name.take(60),
                        "prompt" to prompt.take(2000),
                        "script" to script.take(12000),
                        "aspectRatio" to safeAspect,
                        "durationSec" to durationSec.coerceIn(5, 1800).toLong(),
                        "visualStyle" to visualStyle.take(80),
                        "language" to language.take(40),
                        "voiceover" to voiceover.take(80),
                        "subtitlesEnabled" to subtitlesEnabled,
                        "status" to safeStatus,
                        "scenes" to sceneMaps,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(ref.id)
            } else {
                val ref = col.document(existingId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "title" to title.trim().ifBlank { "Untitled Video" }.take(140),
                        "mode" to mode.name.take(60),
                        "prompt" to prompt.take(2000),
                        "script" to script.take(12000),
                        "aspectRatio" to safeAspect,
                        "durationSec" to durationSec.coerceIn(5, 1800).toLong(),
                        "visualStyle" to visualStyle.take(80),
                        "language" to language.take(40),
                        "voiceover" to voiceover.take(80),
                        "subtitlesEnabled" to subtitlesEnabled,
                        "status" to safeStatus,
                        "scenes" to sceneMaps,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
                Result.success(existingId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVideoProject(projectId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/videoProjects/$projectId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "videoProjects").document(projectId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Personal Life Items ----

    fun observeLifeItems(): Flow<List<LifeItemRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/lifeItems"
        val query = userCol(uid, "lifeItems")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    LifeItemRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun addLifeItem(
        itemType: LifeItemType,
        title: String,
        details: String,
        category: String,
        amount: Double = 0.0,
        dueLabel: String = "",
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/lifeItems"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "lifeItems").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "itemType" to itemType.name,
                    "title" to title.trim().ifBlank { "Item" }.take(160),
                    "details" to details.take(2000),
                    "category" to category.take(60),
                    "completed" to false,
                    "amount" to amount.coerceIn(0.0, 100000000.0),
                    "dueLabel" to dueLabel.take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLifeItem(itemId: String, completed: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/lifeItems/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "lifeItems").document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLifeItem(itemId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/lifeItems/$itemId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "lifeItems").document(itemId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // ---- Cloudinary Media Assets ----

    fun observeMediaAssets(): Flow<List<MediaAssetRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/mediaAssets"
        val query = userCol(uid, "mediaAssets")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(
                    MediaAssetRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
            }
        emitAll(observeSafe(path, uid, query))
    }

    suspend fun addMediaAsset(
        title: String,
        uploadResult: CloudinaryUploadResult,
        purpose: MediaPurpose,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/mediaAssets"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "mediaAssets").document()
            docPath = ref.path
            val safeTitle = title.trim().ifBlank { "${purpose.label} Asset" }.take(140)
            val safeMode = if (uploadResult.uploadMode == "SIGNED") "SIGNED" else "UNSIGNED"
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to safeTitle,
                    "publicId" to uploadResult.publicId.take(255),
                    "secureUrl" to uploadResult.secureUrl.take(1000),
                    "thumbnailUrl" to uploadResult.thumbnailUrl.take(1000),
                    "resourceType" to uploadResult.resourceType.name,
                    "purpose" to purpose.name,
                    "format" to uploadResult.format.take(24),
                    "bytes" to uploadResult.bytes.coerceIn(0L, 2_000_000_000L),
                    "width" to uploadResult.width.toLong().coerceIn(0L, 16_384L),
                    "height" to uploadResult.height.toLong().coerceIn(0L, 16_384L),
                    "durationSec" to uploadResult.durationSec.coerceIn(0.0, 86_400.0),
                    "uploadMode" to safeMode,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMediaAssetMeta(
        assetId: String,
        title: String,
        purpose: MediaPurpose,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/mediaAssets/$assetId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "mediaAssets").document(assetId)
            docPath = ref.path
            val safeTitle = title.trim().ifBlank { "${purpose.label} Asset" }.take(140)
            ref.update(
                mapOf(
                    "title" to safeTitle,
                    "purpose" to purpose.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMediaAsset(assetId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauth"}/mediaAssets/$assetId"
        return try {
            val uid = requireUserId()
            val ref = userCol(uid, "mediaAssets").document(assetId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
