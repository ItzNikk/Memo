package com.itznikk.memo.domain.model

import androidx.compose.runtime.Immutable
import kotlinx.serialization.Serializable

enum class MemoryType(val label: String) {
    SCREENSHOT("Screenshot"),
    ARTICLE("Article"),
    WEBSITE("Website"),
    TEXT_SNIPPET("Snippet"),
    IMAGE("Image"),
    DOCUMENT("Document"),
    SHARED("Shared")
}

enum class AiProcessingStatus(val label: String) {
    PENDING("Queued"),
    PROCESSING("Analyzing"),
    INDEXED_BASIC("Indexed"),
    INDEXED_AI("AI Enhanced"),
    FAILED("Needs Retry")
}

enum class EntityKind {
    DATE,
    PRICE,
    ADDRESS,
    URL,
    EMAIL,
    PHONE,
    TASK
}

@Immutable
@Serializable
data class ExtractedEntity(
    val kind: EntityKind,
    val value: String
)

@Immutable
data class MemoryItem(
    val id: Long = 0L,
    val title: String,
    val summary: String,
    val rawText: String,
    val ocrText: String,
    val accessibilityText: String,
    val sourceAppName: String,
    val sourcePackage: String,
    val sourceUrl: String?,
    val memoryType: MemoryType,
    val imagePath: String?,
    val thumbnailPath: String?,
    val imageHash: String?,
    val textHash: String,
    val embedding: FloatArray,
    val keywords: List<String>,
    val extractedDates: List<String>,
    val extractedEntities: List<ExtractedEntity>,
    val collectionId: Long?,
    val suggestedCollectionName: String?,
    val isFavorite: Boolean,
    val aiStatus: AiProcessingStatus,
    val createdAt: Long,
    val updatedAt: Long,
    val isDeleted: Boolean = false
) {
    val combinedSearchText: String
        get() = listOf(title, summary, ocrText, accessibilityText, rawText, sourceAppName, sourceUrl.orEmpty())
            .filter { it.isNotBlank() }
            .joinToString("\n")

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MemoryItem) return false
        return id == other.id &&
            title == other.title &&
            summary == other.summary &&
            rawText == other.rawText &&
            ocrText == other.ocrText &&
            accessibilityText == other.accessibilityText &&
            sourceAppName == other.sourceAppName &&
            sourcePackage == other.sourcePackage &&
            sourceUrl == other.sourceUrl &&
            memoryType == other.memoryType &&
            imagePath == other.imagePath &&
            thumbnailPath == other.thumbnailPath &&
            imageHash == other.imageHash &&
            textHash == other.textHash &&
            embedding.contentEquals(other.embedding) &&
            keywords == other.keywords &&
            extractedDates == other.extractedDates &&
            extractedEntities == other.extractedEntities &&
            collectionId == other.collectionId &&
            suggestedCollectionName == other.suggestedCollectionName &&
            isFavorite == other.isFavorite &&
            aiStatus == other.aiStatus &&
            createdAt == other.createdAt &&
            updatedAt == other.updatedAt &&
            isDeleted == other.isDeleted
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + updatedAt.hashCode()
        result = 31 * result + isFavorite.hashCode()
        result = 31 * result + aiStatus.hashCode()
        result = 31 * result + (collectionId?.hashCode() ?: 0)
        return result
    }
}

@Immutable
data class MemoryCollection(
    val id: Long = 0L,
    val name: String,
    val description: String,
    val accentColorHex: Long,
    val iconKey: String,
    val isSystem: Boolean,
    val sortOrder: Int,
    val memoryCount: Int = 0,
    val previewThumbnails: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis()
)

enum class ChatRole {
    USER,
    ASSISTANT
}

@Immutable
data class ChatMessage(
    val id: Long = 0L,
    val conversationId: String,
    val role: ChatRole,
    val content: String,
    val referencedMemoryIds: List<Long>,
    val isGroundedRetrievalOnly: Boolean,
    val createdAt: Long
)

@Immutable
data class SearchFilter(
    val query: String = "",
    val memoryType: MemoryType? = null,
    val sourcePackage: String? = null,
    val collectionId: Long? = null,
    val favoritesOnly: Boolean = false,
    val fromEpochMs: Long? = null,
    val toEpochMs: Long? = null
)

@Immutable
data class SearchResult(
    val memory: MemoryItem,
    val relevanceScore: Float,
    val highlightedSnippets: List<String>,
    val matchReason: String
)

enum class LocalModelKind {
    TEXT_GENERATION,
    EMBEDDING
}

@Immutable
data class LocalModelSpec(
    val id: String,
    val name: String,
    val family: String,
    val kind: LocalModelKind,
    val formatLabel: String,
    val downloadUrl: String,
    val sha256: String,
    val sizeBytes: Long,
    val minRamMb: Int,
    val description: String,
    val fileName: String
)

enum class ModelInstallState {
    NOT_INSTALLED,
    DOWNLOADING,
    VERIFYING,
    INSTALLED,
    ERROR
}

@Immutable
data class LocalModelStatus(
    val spec: LocalModelSpec,
    val state: ModelInstallState,
    val progress: Float = 0f,
    val downloadedBytes: Long = 0L,
    val localPath: String? = null,
    val errorMessage: String? = null,
    val isActive: Boolean = false,
    val isRecommendedForDevice: Boolean = true,
    val compatibilityNote: String? = null
)
