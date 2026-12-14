package com.example.core

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.serialization.Serializable

enum class NovaDestination(val label: String, val breadcrumb: String) {
    OVERVIEW("Overview", "Overview"),
    CHAT("AI Chat", "AI Chat"),
    WORKBENCH("Workbench", "Workbench"),
    DOCUMENTS("Documents", "Documents"),
    CODE_STUDIO("Code Studio", "Code Studio"),
    RESEARCH("Research", "Research"),
    IMAGE_STUDIO("Image Studio", "Image Studio"),
    MEMORY("Memory", "Memory"),
    SETTINGS("Settings", "Settings"),
    ADMIN("Admin Center", "Admin Center")
}

@Serializable
sealed interface NovaRoute {
    @Serializable data object Overview : NovaRoute
    @Serializable data object Chat : NovaRoute
    @Serializable data object Workbench : NovaRoute
    @Serializable data object Documents : NovaRoute
    @Serializable data object CodeStudio : NovaRoute
    @Serializable data object Research : NovaRoute
    @Serializable data object ImageStudio : NovaRoute
    @Serializable data object Memory : NovaRoute
    @Serializable data object Settings : NovaRoute
    @Serializable data object Admin : NovaRoute
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface StreamState {
    data object Idle : StreamState
    data object Loading : StreamState
    data class Streaming(val text: String) : StreamState
    data class Success(val text: String, val model: String = "") : StreamState
    data class Error(val message: String) : StreamState
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Workspace owner",
    val email: String? = null,
    val photoUrl: String? = null,
    val planName: String = "Free plan",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New conversation",
    val lastMessage: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = "user",
    val content: String = "",
    val model: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WorkspaceDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val filename: String = "",
    val mediaType: String = "text/plain",
    val content: String = "",
    val sizeBytes: Long = 0L,
    val lastSummary: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CodeFile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val filename: String = "",
    val language: String = "python",
    val content: String = "",
    val sizeBytes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val content: String = "",
    val category: String = "general",
    val tags: List<String> = emptyList(),
    val pinned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResearchResultItem(
    val title: String = "",
    val url: String = "",
    val snippet: String = "",
    val source: String = ""
)

@Keep
@IgnoreExtraProperties
data class ResearchSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val query: String = "",
    val results: List<ResearchResultItem> = emptyList(),
    val summary: String? = null,
    val summaryModel: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val modelId: String = "",
    val feature: String = "chat",
    val promptTokens: Long = 0L,
    val completionTokens: Long = 0L,
    val totalTokens: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImageHistoryRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prompt: String = "",
    val aspectRatio: String = "1:1",
    val modelId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminModel(
    @DocumentId val id: String = "",
    val name: String = "",
    val modelId: String = "",
    val active: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminPricing(
    @DocumentId val id: String = "",
    val modelId: String = "",
    val inputCostPer1m: Double = 0.0,
    val outputCostPer1m: Double = 0.0,
    val currency: String = "TZS",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminPlan(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String? = null,
    val priceTzs: Double? = null,
    val billingPeriod: String = "monthly",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val adminUid: String = "",
    val adminEmail: String? = null,
    val targetUserId: String? = null,
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
