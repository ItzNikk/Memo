package com.itznikk.memo.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "memories",
    indices = [
        Index(value = ["collection_id"]),
        Index(value = ["created_at"]),
        Index(value = ["is_deleted"]),
        Index(value = ["image_hash"]),
        Index(value = ["text_hash"]),
        Index(value = ["source_package"])
    ]
)
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val summary: String,
    @ColumnInfo(name = "raw_text")
    val rawText: String,
    @ColumnInfo(name = "ocr_text")
    val ocrText: String,
    @ColumnInfo(name = "accessibility_text")
    val accessibilityText: String,
    @ColumnInfo(name = "source_app_name")
    val sourceAppName: String,
    @ColumnInfo(name = "source_package")
    val sourcePackage: String,
    @ColumnInfo(name = "source_url")
    val sourceUrl: String?,
    @ColumnInfo(name = "memory_type")
    val memoryType: String,
    @ColumnInfo(name = "image_path")
    val imagePath: String?,
    @ColumnInfo(name = "thumbnail_path")
    val thumbnailPath: String?,
    @ColumnInfo(name = "image_hash")
    val imageHash: String?,
    @ColumnInfo(name = "text_hash")
    val textHash: String,
    @ColumnInfo(name = "embedding_json")
    val embeddingJson: String,
    @ColumnInfo(name = "keywords_json")
    val keywordsJson: String,
    @ColumnInfo(name = "extracted_dates_json")
    val extractedDatesJson: String,
    @ColumnInfo(name = "extracted_entities_json")
    val extractedEntitiesJson: String,
    @ColumnInfo(name = "collection_id")
    val collectionId: Long?,
    @ColumnInfo(name = "suggested_collection_name")
    val suggestedCollectionName: String?,
    @ColumnInfo(name = "is_favorite")
    val isFavorite: Boolean,
    @ColumnInfo(name = "ai_status")
    val aiStatus: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,
    @ColumnInfo(name = "is_deleted")
    val isDeleted: Boolean = false
)

@Fts4(contentEntity = MemoryEntity::class)
@Entity(tableName = "memories_fts")
data class MemoryFtsEntity(
    val title: String,
    val summary: String,
    @ColumnInfo(name = "raw_text")
    val rawText: String,
    @ColumnInfo(name = "ocr_text")
    val ocrText: String,
    @ColumnInfo(name = "accessibility_text")
    val accessibilityText: String,
    @ColumnInfo(name = "source_app_name")
    val sourceAppName: String,
    @ColumnInfo(name = "source_url")
    val sourceUrl: String?,
    @ColumnInfo(name = "keywords_json")
    val keywordsJson: String
)

@Entity(
    tableName = "collections",
    indices = [Index(value = ["name"], unique = true)]
)
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val description: String,
    @ColumnInfo(name = "accent_color_hex")
    val accentColorHex: Long,
    @ColumnInfo(name = "icon_key")
    val iconKey: String,
    @ColumnInfo(name = "is_system")
    val isSystem: Boolean,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)

@Entity(
    tableName = "chat_messages",
    indices = [Index(value = ["conversation_id", "created_at"])]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "conversation_id")
    val conversationId: String,
    val role: String,
    val content: String,
    @ColumnInfo(name = "referenced_memory_ids_json")
    val referencedMemoryIdsJson: String,
    @ColumnInfo(name = "is_grounded_retrieval_only")
    val isGroundedRetrievalOnly: Boolean,
    @ColumnInfo(name = "created_at")
    val createdAt: Long
)

@Entity(tableName = "downloaded_models")
data class DownloadedModelEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "local_path")
    val localPath: String,
    @ColumnInfo(name = "sha256")
    val sha256: String,
    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,
    @ColumnInfo(name = "installed_at")
    val installedAt: Long
)
