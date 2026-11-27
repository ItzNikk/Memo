package com.itznikk.memo.data.local

import com.itznikk.memo.data.local.entity.ChatMessageEntity
import com.itznikk.memo.data.local.entity.CollectionEntity
import com.itznikk.memo.data.local.entity.MemoryEntity
import com.itznikk.memo.domain.model.AiProcessingStatus
import com.itznikk.memo.domain.model.ChatMessage
import com.itznikk.memo.domain.model.ChatRole
import com.itznikk.memo.domain.model.ExtractedEntity
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object EntityMappers {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun MemoryEntity.toDomain(): MemoryItem {
        return MemoryItem(
            id = id,
            title = title,
            summary = summary,
            rawText = rawText,
            ocrText = ocrText,
            accessibilityText = accessibilityText,
            sourceAppName = sourceAppName,
            sourcePackage = sourcePackage,
            sourceUrl = sourceUrl,
            memoryType = runCatching { MemoryType.valueOf(memoryType) }.getOrDefault(MemoryType.SCREENSHOT),
            imagePath = imagePath,
            thumbnailPath = thumbnailPath,
            imageHash = imageHash,
            textHash = textHash,
            embedding = decodeFloatArray(embeddingJson),
            keywords = decodeStringList(keywordsJson),
            extractedDates = decodeStringList(extractedDatesJson),
            extractedEntities = decodeEntities(extractedEntitiesJson),
            collectionId = collectionId,
            suggestedCollectionName = suggestedCollectionName,
            isFavorite = isFavorite,
            aiStatus = runCatching { AiProcessingStatus.valueOf(aiStatus) }.getOrDefault(AiProcessingStatus.PENDING),
            createdAt = createdAt,
            updatedAt = updatedAt,
            isDeleted = isDeleted
        )
    }

    fun MemoryItem.toEntity(): MemoryEntity {
        return MemoryEntity(
            id = id,
            title = title,
            summary = summary,
            rawText = rawText,
            ocrText = ocrText,
            accessibilityText = accessibilityText,
            sourceAppName = sourceAppName,
            sourcePackage = sourcePackage,
            sourceUrl = sourceUrl,
            memoryType = memoryType.name,
            imagePath = imagePath,
            thumbnailPath = thumbnailPath,
            imageHash = imageHash,
            textHash = textHash,
            embeddingJson = json.encodeToString(embedding.toList()),
            keywordsJson = json.encodeToString(keywords),
            extractedDatesJson = json.encodeToString(extractedDates),
            extractedEntitiesJson = json.encodeToString(extractedEntities),
            collectionId = collectionId,
            suggestedCollectionName = suggestedCollectionName,
            isFavorite = isFavorite,
            aiStatus = aiStatus.name,
            createdAt = createdAt,
            updatedAt = updatedAt,
            isDeleted = isDeleted
        )
    }

    fun CollectionEntity.toDomain(
        memoryCount: Int = 0,
        previewThumbnails: List<String> = emptyList()
    ): MemoryCollection {
        return MemoryCollection(
            id = id,
            name = name,
            description = description,
            accentColorHex = accentColorHex,
            iconKey = iconKey,
            isSystem = isSystem,
            sortOrder = sortOrder,
            memoryCount = memoryCount,
            previewThumbnails = previewThumbnails,
            createdAt = createdAt
        )
    }

    fun ChatMessageEntity.toDomain(): ChatMessage {
        return ChatMessage(
            id = id,
            conversationId = conversationId,
            role = runCatching { ChatRole.valueOf(role) }.getOrDefault(ChatRole.ASSISTANT),
            content = content,
            referencedMemoryIds = decodeLongList(referencedMemoryIdsJson),
            isGroundedRetrievalOnly = isGroundedRetrievalOnly,
            createdAt = createdAt
        )
    }

    fun ChatMessage.toEntity(): ChatMessageEntity {
        return ChatMessageEntity(
            id = id,
            conversationId = conversationId,
            role = role.name,
            content = content,
            referencedMemoryIdsJson = json.encodeToString(referencedMemoryIds),
            isGroundedRetrievalOnly = isGroundedRetrievalOnly,
            createdAt = createdAt
        )
    }

    private fun decodeFloatArray(raw: String): FloatArray {
        if (raw.isBlank()) return FloatArray(0)
        return runCatching { json.decodeFromString<List<Float>>(raw).toFloatArray() }
            .getOrDefault(FloatArray(0))
    }

    private fun decodeStringList(raw: String): List<String> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeLongList(raw: String): List<Long> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<Long>>(raw) }.getOrDefault(emptyList())
    }

    private fun decodeEntities(raw: String): List<ExtractedEntity> {
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<ExtractedEntity>>(raw) }.getOrDefault(emptyList())
    }
}
