package com.example.data

import android.content.Context
import com.example.R
import com.example.core.AdminAuditLog
import com.example.core.AdminModel
import com.example.core.AdminPlan
import com.example.core.AdminPricing
import com.example.core.ChatMessage
import com.example.core.CodeFile
import com.example.core.Conversation
import com.example.core.ImageHistoryRecord
import com.example.core.MemoryItem
import com.example.core.OperationType
import com.example.core.ResearchResultItem
import com.example.core.ResearchSession
import com.example.core.UsageRecord
import com.example.core.UserProfile
import com.example.core.WorkspaceDocument
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class NovaFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun <T> Flow<T>.handleStreamErrors(op: OperationType, path: String, uid: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val exceptionToLog = firestoreError ?: (error as? Exception)
            if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(exceptionToLog, op, path)
            }
            throw error
        }

    // --- User Profile ---

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val displayName = (user.displayName ?: user.email?.substringBefore('@') ?: "Workspace owner")
                .trim().ifBlank { "Workspace owner" }.take(100)
            val email = user.email?.trim()?.take(254)
            val photoUrl = user.photoUrl?.toString()?.take(500)

            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "planName" to "Free plan",
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                val updatePayload = mapOf(
                    "displayName" to displayName,
                    "email" to email,
                    "photoUrl" to photoUrl,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.GET, path, uid)
        )
    }

    // --- Conversations & Messages ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/conversations"
        emitAll(
            db.collection("users").document(uid).collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    fun observeMessages(userId: String, conversationId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun createConversation(title: String = "New conversation"): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("conversations").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "New conversation" }.take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessageAndTouchConversation(
        conversationId: String,
        role: String,
        content: String,
        model: String? = null,
        updateTitleIfDefault: String? = null
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            path = msgRef.path
            val msgPayload = mapOf(
                "userId" to uid,
                "conversationId" to conversationId,
                "role" to role,
                "content" to content.trim().take(24000),
                "model" to model?.take(160),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            msgRef.set(msgPayload).await()

            val convUpdate = mutableMapOf<String, Any>(
                "lastMessage" to content.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updateTitleIfDefault.isNullOrBlank()) {
                convUpdate["title"] = updateTitleIfDefault.trim().take(60)
            }
            convRef.update(convUpdate).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/conversations/$conversationId"
        return try {
            val uid = requireUserId()
            val convRef = db.collection("users").document(uid).collection("conversations").document(conversationId)
            path = convRef.path
            val messages = convRef.collection("messages").get().await()
            for (doc in messages.documents) {
                doc.reference.delete().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Documents ---

    fun observeDocuments(userId: String): Flow<List<WorkspaceDocument>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/documents"
        emitAll(
            db.collection("users").document(uid).collection("documents")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(WorkspaceDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveDocument(filename: String, mediaType: String, content: String, sizeBytes: Long): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("documents").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "filename" to filename.trim().take(200),
                "mediaType" to mediaType.trim().take(120),
                "content" to content.take(60000),
                "sizeBytes" to sizeBytes.coerceIn(1L, 1_048_576L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDocumentSummary(documentId: String, summary: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$documentId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("documents").document(documentId)
            path = ref.path
            ref.update(
                mapOf(
                    "lastSummary" to summary.take(20000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(documentId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/documents/$documentId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("documents").document(documentId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Code Studio Files ---

    fun observeCodeFiles(userId: String): Flow<List<CodeFile>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/codeFiles"
        emitAll(
            db.collection("users").document(uid).collection("codeFiles")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(CodeFile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveCodeFile(
        fileId: String?,
        filename: String,
        language: String,
        content: String
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/codeFiles"
        return try {
            val uid = requireUserId()
            val cleanName = filename.trim().take(120)
            val safeContent = content.take(100_000)
            val bytes = safeContent.toByteArray(Charsets.UTF_8).size.toLong().coerceIn(0L, 100_000L)
            val coll = db.collection("users").document(uid).collection("codeFiles")
            if (fileId.isNullOrBlank()) {
                val ref = coll.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "filename" to cleanName,
                        "language" to language.take(40),
                        "content" to safeContent,
                        "sizeBytes" to bytes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(ref.id)
            } else {
                val ref = coll.document(fileId)
                path = ref.path
                ref.update(
                    mapOf(
                        "filename" to cleanName,
                        "language" to language.take(40),
                        "content" to safeContent,
                        "sizeBytes" to bytes,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(fileId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (fileId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCodeFile(fileId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/codeFiles/$fileId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("codeFiles").document(fileId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Memories ---

    fun observeMemories(userId: String): Flow<List<MemoryItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("pinned", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<MemoryItem> { it.pinned }.thenByDescending { it.updatedAt?.seconds ?: 0L })
                }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveMemory(
        memoryId: String?,
        title: String,
        content: String,
        category: String,
        tags: List<String>,
        pinned: Boolean = false
    ): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val cleanTags = tags.map { it.trim().lowercase().take(30) }.filter { it.isNotBlank() }.distinct().take(10)
            val safeCategory = category.lowercase().takeIf {
                it in setOf("general", "preference", "project", "work", "goal", "instruction")
            } ?: "general"
            val coll = db.collection("users").document(uid).collection("memories")
            if (memoryId.isNullOrBlank()) {
                val ref = coll.document()
                path = ref.path
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "title" to title.trim().take(120),
                        "content" to content.trim().take(5000),
                        "category" to safeCategory,
                        "tags" to cleanTags,
                        "pinned" to pinned,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(ref.id)
            } else {
                val ref = coll.document(memoryId)
                path = ref.path
                ref.update(
                    mapOf(
                        "title" to title.trim().take(120),
                        "content" to content.trim().take(5000),
                        "category" to safeCategory,
                        "tags" to cleanTags,
                        "pinned" to pinned,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(memoryId)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (memoryId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryPin(memoryId: String, pinned: Boolean): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.update(mapOf("pinned" to pinned, "updatedAt" to FieldValue.serverTimestamp())).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("memories").document(memoryId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Research Sessions ---

    fun observeResearchSessions(userId: String): Flow<List<ResearchSession>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/research"
        emitAll(
            db.collection("users").document(uid).collection("research")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap -> snap.toObjects(ResearchSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun saveResearchSession(query: String, results: List<ResearchResultItem>): Result<String> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/research"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("research").document()
            path = ref.path
            val resultMaps = results.take(10).map {
                mapOf(
                    "title" to it.title.take(300),
                    "url" to it.url.take(2000),
                    "snippet" to it.snippet.take(1200),
                    "source" to it.source.take(80)
                )
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "query" to query.trim().take(500),
                    "results" to resultMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateResearchSummary(researchId: String, summary: String, modelId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/research/$researchId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("research").document(researchId)
            path = ref.path
            ref.update(
                mapOf(
                    "summary" to summary.take(20000),
                    "summaryModel" to modelId.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteResearchSession(researchId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/research/$researchId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("research").document(researchId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Usage & Image History ---

    fun observeUsageRecords(userId: String): Flow<List<UsageRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/usage"
        emitAll(
            db.collection("users").document(uid).collection("usage")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap -> snap.toObjects(UsageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun recordUsage(
        modelId: String,
        feature: String,
        promptTokens: Long,
        completionTokens: Long,
        totalTokens: Long
    ): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/usage"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("usage").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "modelId" to modelId.take(160),
                    "feature" to feature.take(40),
                    "promptTokens" to promptTokens.coerceAtLeast(0L),
                    "completionTokens" to completionTokens.coerceAtLeast(0L),
                    "totalTokens" to totalTokens.coerceAtLeast(0L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeImageHistory(userId: String): Flow<List<ImageHistoryRecord>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/imageHistory"
        emitAll(
            db.collection("users").document(uid).collection("imageHistory")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { snap -> snap.toObjects(ImageHistoryRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun recordImageGeneration(prompt: String, aspectRatio: String, modelId: String): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/imageHistory"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("imageHistory").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "prompt" to prompt.trim().take(1000),
                    "aspectRatio" to aspectRatio.take(20),
                    "modelId" to modelId.take(160),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Admin Center ---

    fun observeAdminModels(): Flow<List<AdminModel>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminModels")
                .snapshots()
                .map { it.toObjects(AdminModel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "adminModels", uid)
        )
    }

    fun observeAdminPlans(): Flow<List<AdminPlan>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminPlans")
                .snapshots()
                .map { it.toObjects(AdminPlan::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "adminPlans", uid)
        )
    }

    fun observeAdminPricing(): Flow<List<AdminPricing>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminPricing")
                .snapshots()
                .map { it.toObjects(AdminPricing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "adminPricing", uid)
        )
    }

    fun observeAdminUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "users", uid)
        )
    }

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("adminAuditLogs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .handleStreamErrors(OperationType.LIST, "adminAuditLogs", uid)
        )
    }

    suspend fun adminCreatePlan(
        name: String,
        description: String,
        priceTzs: Double?,
        billingPeriod: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("adminPlans").document()
        val payload = mapOf(
            "name" to name.trim().take(80),
            "description" to description.trim().takeIf { it.isNotEmpty() }?.take(500),
            "priceTzs" to priceTzs?.coerceAtLeast(0.0),
            "billingPeriod" to billingPeriod,
            "active" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        ref.set(payload).await()
        logAdminAction(uid, "plan_created", null, "Created plan $name")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "adminPlans")
        Result.failure(e)
    }

    suspend fun adminSavePricing(modelId: String, inputRate: Double, outputRate: Double): Result<Unit> = try {
        val uid = requireUserId()
        val safeKey = modelId.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val ref = db.collection("adminPricing").document(safeKey)
        ref.set(
            mapOf(
                "modelId" to modelId.trim().take(160),
                "inputCostPer1m" to inputRate.coerceAtLeast(0.0),
                "outputCostPer1m" to outputRate.coerceAtLeast(0.0),
                "currency" to "TZS",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction(uid, "pricing_updated", null, "Updated TZS rates for $modelId")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "adminPricing")
        Result.failure(e)
    }

    suspend fun adminAddModel(name: String, modelId: String): Result<Unit> = try {
        val uid = requireUserId()
        val ref = db.collection("adminModels").document()
        ref.set(
            mapOf(
                "name" to name.trim().take(80),
                "modelId" to modelId.trim().take(160),
                "active" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logAdminAction(uid, "model_added", null, "Registered model $modelId")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "adminModels")
        Result.failure(e)
    }

    suspend fun adminToggleUserActive(targetUserId: String, active: Boolean): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("users").document(targetUserId)
            .update(mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        logAdminAction(uid, if (active) "user_activated" else "user_suspended", targetUserId, "Updated user status")
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$targetUserId")
        Result.failure(e)
    }

    private suspend fun logAdminAction(
        adminUid: String,
        action: String,
        targetUserId: String?,
        details: String
    ) {
        val payload = mapOf(
            "action" to action.take(80),
            "adminUid" to adminUid,
            "adminEmail" to auth.currentUser?.email?.take(254),
            "targetUserId" to targetUserId?.take(128),
            "details" to details.take(500),
            "createdAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null } as Map<String, Any>
        db.collection("adminAuditLogs").document().set(payload).await()
    }
}
