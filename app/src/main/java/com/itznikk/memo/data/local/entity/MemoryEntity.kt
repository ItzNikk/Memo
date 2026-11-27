package com.itznikk.memo.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import com.itznikk.memo.data.model.AiProcessingStatus
import com.itznikk.memo.data.model.MemoryType
import com.itznikk.memo.data.model.ModelStatus
import kotlinx.serialization.Serializable

@Immutable
@Entity(
    tableName = "memories",
    indices = [
        Index(value = ["collectionId"]),
        Index(value = ["createdAt"]),
        Index(value = ["isDeleted"]),
        Index(value = ["textHash"]),
        Index(value = ["imageHash"])
    ]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val summary: String,
    val rawText: String,
    val ocrText: String,
    val accessibilityText: String,
    val sourceAppName: String,
    val sourcePackage: String,
    val sourceUrl: String? = null,
    val memoryType: MemoryType = MemoryType.SCREENSHOT,
    val imagePath: String? = null,
    val thumbnailPath: String? = null,
    val imageHash: String? = null,
    val textHash: String = "",
    val embeddingJson: String = "[]",
    val keywords: String = "",
    val extractedDatesJson: String = "[]",
    val extractedEntitiesJson: String = "[]",
    val collectionId: Long? = null,
    val suggestedCollectionName: String? = null,
    val isFavorite: Boolean = false,
    val aiStatus: AiProcessingStatus = AiProcessingStatus.PENDING,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false
)

@Fts4(contentEntity = MemoryEntity::class)
@Entity(tableName = "memories_fts")
data class MemoryFtsEntity(
    val title: String,
    val summary: String,
    val rawText: String,
    val ocrText: String,
    val keywords: String,
    val sourceAppName: String,
    val sourceUrl: String?
)

@Immutable
@Entity(
    tableName = "collections",
    indices = [Index(value = ["name"], unique = true)]
)
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String = "",
    val accentHex: Long = 0xFF63B3FF,
    val iconKey: String = "folder",
    val isSystemDefault: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class CollectionWithCount(
    @Embedded val collection: CollectionEntity,
    @ColumnInfo(name = "memoryCount") val memoryCount: Int,
    @ColumnInfo(name = "coverImagePath") val coverImagePath: String?
)

@Immutable
@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val role: String, // "user" or "assistant"
    val content: String,
    val referencedMemoryIdsJson: String = "[]",
    val isGroundedOnly: Boolean = true,
    val modelLabel: String = "Offline Retrieval",
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "model_records")
data class ModelRecordEntity(
    @PrimaryKey
    val id: String,
    val localPath: String? = null,
    val status: ModelStatus = ModelStatus.NOT_DOWNLOADED,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val sha256Verified: Boolean = false,
    val errorMessage: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
data class ExtractedEntity(
    val kind: String, // "DATE", "PRICE", "ADDRESS", "URL", "EMAIL", "TASK"
    val value: String
)
