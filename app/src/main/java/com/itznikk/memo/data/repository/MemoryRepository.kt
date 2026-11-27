package com.itznikk.memo.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.itznikk.memo.ai.HybridSearchEngine
import com.itznikk.memo.ai.MemoryIntelligenceEngine
import com.itznikk.memo.ai.OcrEngine
import com.itznikk.memo.data.local.EntityMappers.toDomain
import com.itznikk.memo.data.local.EntityMappers.toEntity
import com.itznikk.memo.data.local.MemoDatabase
import com.itznikk.memo.data.local.entity.ChatMessageEntity
import com.itznikk.memo.data.local.entity.CollectionEntity
import com.itznikk.memo.data.local.entity.MemoryEntity
import com.itznikk.memo.domain.model.AiProcessingStatus
import com.itznikk.memo.domain.model.ChatMessage
import com.itznikk.memo.domain.model.ChatRole
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.domain.model.SearchFilter
import com.itznikk.memo.domain.model.SearchResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

sealed interface CaptureSaveOutcome {
    data class Saved(val memoryId: Long) : CaptureSaveOutcome
    data class DuplicateDetected(val existingMemoryId: Long, val title: String) : CaptureSaveOutcome
}

@Serializable
data class BackupPayload(
    val formatVersion: Int = 1,
    val exportedAt: Long,
    val collections: List<BackupCollection>,
    val memories: List<BackupMemory>
)

@Serializable
data class BackupCollection(
    val name: String,
    val description: String,
    val accentColorHex: Long,
    val iconKey: String,
    val isSystem: Boolean,
    val sortOrder: Int
)

@Serializable
data class BackupMemory(
    val title: String,
    val summary: String,
    val rawText: String,
    val ocrText: String,
    val accessibilityText: String,
    val sourceAppName: String,
    val sourcePackage: String,
    val sourceUrl: String?,
    val memoryType: String,
    val collectionName: String?,
    val isFavorite: Boolean,
    val createdAt: Long
)

class MemoryRepository(
    private val context: Context,
    private val database: MemoDatabase,
    private val ocrEngine: OcrEngine,
    private val intelligence: MemoryIntelligenceEngine = MemoryIntelligenceEngine,
    private val searchEngine: HybridSearchEngine = HybridSearchEngine()
) {
    private val memoryDao = database.memoryDao()
    private val collectionDao = database.collectionDao()
    private val chatDao = database.chatDao()
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    private val capturesDir: File
        get() = File(context.filesDir, "memories/captures").apply { mkdirs() }

    private val thumbsDir: File
        get() = File(context.filesDir, "memories/thumbs").apply { mkdirs() }

    val memoriesFlow: Flow<List<MemoryItem>> = memoryDao.observeAllActive()
        .map { list -> list.map { it.toDomain() } }

    val favoritesFlow: Flow<List<MemoryItem>> = memoryDao.observeFavorites()
        .map { list -> list.map { it.toDomain() } }

    val processingCountFlow: Flow<Int> = memoryDao.observeProcessing()
        .map { it.size }

    val distinctSourcesFlow = memoryDao.observeDistinctSources()

    val collectionsFlow: Flow<List<MemoryCollection>> = combine(
        collectionDao.observeAll(),
        memoryDao.observeAllActive()
    ) { collections, memories ->
        val grouped = memories.groupBy { it.collectionId }
        collections.map { col ->
            val items = grouped[col.id].orEmpty()
            val thumbs = items.mapNotNull { it.thumbnailPath ?: it.imagePath }.take(4)
            col.toDomain(memoryCount = items.size, previewThumbnails = thumbs)
        }
    }

    fun observeMemory(id: Long): Flow<MemoryItem?> = memoryDao.observeById(id).map { it?.toDomain() }

    fun observeMemoriesInCollection(collectionId: Long): Flow<List<MemoryItem>> =
        memoryDao.observeByCollection(collectionId).map { list -> list.map { it.toDomain() } }

    fun observeChat(conversationId: String = "default"): Flow<List<ChatMessage>> =
        chatDao.observeConversation(conversationId).map { list -> list.map { it.toDomain() } }

    suspend fun saveBitmapCaptureInitial(
        bitmap: Bitmap,
        accessibilityText: String,
        sourceAppName: String,
        sourcePackage: String,
        sourceUrl: String?,
        explicitType: MemoryType = MemoryType.SCREENSHOT
    ): CaptureSaveOutcome = withContext(Dispatchers.IO) {
        val imageHash = intelligence.computePerceptualHash(bitmap)
        val existingAll = memoryDao.getAllActiveOnce()
        val nearDup = existingAll.firstOrNull {
            intelligence.areHashesNearDuplicate(it.imageHash, imageHash)
        }
        if (nearDup != null && accessibilityText.isBlank()) {
            return@withContext CaptureSaveOutcome.DuplicateDetected(nearDup.id, nearDup.title)
        }

        val fileId = UUID.randomUUID().toString()
        val imageFile = File(capturesDir, "$fileId.jpg")
        val thumbFile = File(thumbsDir, "$fileId.jpg")

        FileOutputStream(imageFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        val thumb = createThumbnailBitmap(bitmap, maxWidth = 480)
        try {
            FileOutputStream(thumbFile).use { out ->
                thumb.compress(Bitmap.CompressFormat.JPEG, 84, out)
            }
        } finally {
            if (thumb != bitmap) thumb.recycle()
        }

        val now = System.currentTimeMillis()
        val quickAnalysis = intelligence.analyze(
            rawText = "",
            ocrText = "",
            accessibilityText = accessibilityText,
            sourceAppName = sourceAppName,
            sourceUrl = sourceUrl,
            explicitType = explicitType,
            hasImage = true
        )

        val matchedCollection = collectionDao.getByName(quickAnalysis.suggestedCollectionName)
        val placeholder = MemoryItem(
            title = quickAnalysis.title,
            summary = quickAnalysis.summary,
            rawText = "",
            ocrText = "",
            accessibilityText = accessibilityText,
            sourceAppName = sourceAppName,
            sourcePackage = sourcePackage,
            sourceUrl = sourceUrl,
            memoryType = explicitType,
            imagePath = imageFile.absolutePath,
            thumbnailPath = thumbFile.absolutePath,
            imageHash = imageHash,
            textHash = quickAnalysis.textHash,
            embedding = quickAnalysis.embedding,
            keywords = quickAnalysis.keywords,
            extractedDates = quickAnalysis.extractedDates,
            extractedEntities = quickAnalysis.extractedEntities,
            collectionId = matchedCollection?.id,
            suggestedCollectionName = quickAnalysis.suggestedCollectionName,
            isFavorite = false,
            aiStatus = AiProcessingStatus.PENDING,
            createdAt = now,
            updatedAt = now
        )
        val id = memoryDao.insert(placeholder.toEntity())
        CaptureSaveOutcome.Saved(id)
    }

    suspend fun processMemoryOcrAndIntelligence(memoryId: Long) = withContext(Dispatchers.IO) {
        val current = memoryDao.getById(memoryId)?.toDomain() ?: return@withContext
        memoryDao.update(current.copy(aiStatus = AiProcessingStatus.PROCESSING, updatedAt = System.currentTimeMillis()).toEntity())

        try {
            val ocrText = if (!current.imagePath.isNullOrBlank()) {
                ocrEngine.extractTextFromFile(current.imagePath)
            } else {
                ""
            }
            val merged = ocrEngine.mergeOcrAndAccessibilityText(ocrText, current.accessibilityText)
            val analysis = intelligence.analyze(
                rawText = current.rawText,
                ocrText = ocrText,
                accessibilityText = current.accessibilityText,
                sourceAppName = current.sourceAppName,
                sourceUrl = current.sourceUrl,
                explicitType = current.memoryType,
                hasImage = current.imagePath != null
            )

            val suggestedCol = collectionDao.getByName(analysis.suggestedCollectionName)
            val updated = current.copy(
                title = analysis.title,
                summary = analysis.summary,
                ocrText = ocrText,
                rawText = if (current.rawText.isBlank()) merged else current.rawText,
                keywords = analysis.keywords,
                extractedDates = analysis.extractedDates,
                extractedEntities = analysis.extractedEntities,
                embedding = analysis.embedding,
                textHash = analysis.textHash,
                collectionId = current.collectionId ?: suggestedCol?.id,
                suggestedCollectionName = analysis.suggestedCollectionName,
                aiStatus = AiProcessingStatus.INDEXED_BASIC,
                updatedAt = System.currentTimeMillis()
            )
            memoryDao.update(updated.toEntity())
        } catch (_: Throwable) {
            memoryDao.update(current.copy(aiStatus = AiProcessingStatus.FAILED, updatedAt = System.currentTimeMillis()).toEntity())
        }
    }

    suspend fun saveSharedContent(
        text: String?,
        imageUris: List<Uri>,
        sourceAppName: String = "Share Sheet"
    ): List<Long> = withContext(Dispatchers.IO) {
        val savedIds = mutableListOf<Long>()
        if (imageUris.isNotEmpty()) {
            for (uri in imageUris) {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val decoded = android.graphics.BitmapFactory.decodeStream(stream)
                    if (decoded != null) {
                        try {
                            val outcome = saveBitmapCaptureInitial(
                                bitmap = decoded,
                                accessibilityText = text.orEmpty(),
                                sourceAppName = sourceAppName,
                                sourcePackage = "android.intent.share",
                                sourceUrl = extractFirstUrl(text),
                                explicitType = MemoryType.IMAGE
                            )
                            when (outcome) {
                                is CaptureSaveOutcome.Saved -> {
                                    processMemoryOcrAndIntelligence(outcome.memoryId)
                                    savedIds.add(outcome.memoryId)
                                }
                                is CaptureSaveOutcome.DuplicateDetected -> {
                                    savedIds.add(outcome.existingMemoryId)
                                }
                            }
                        } finally {
                            decoded.recycle()
                        }
                    }
                }
            }
        } else if (!text.isNullOrBlank()) {
            val url = extractFirstUrl(text)
            val analysis = intelligence.analyze(
                rawText = text,
                ocrText = "",
                accessibilityText = "",
                sourceAppName = sourceAppName,
                sourceUrl = url,
                explicitType = null,
                hasImage = false
            )
            val existing = memoryDao.findExactDuplicate(analysis.textHash, null)
            if (existing != null) {
                savedIds.add(existing.id)
            } else {
                val col = collectionDao.getByName(analysis.suggestedCollectionName)
                val now = System.currentTimeMillis()
                val item = MemoryItem(
                    title = analysis.title,
                    summary = analysis.summary,
                    rawText = text,
                    ocrText = "",
                    accessibilityText = "",
                    sourceAppName = sourceAppName,
                    sourcePackage = "android.intent.share",
                    sourceUrl = url,
                    memoryType = analysis.inferredType,
                    imagePath = null,
                    thumbnailPath = null,
                    imageHash = null,
                    textHash = analysis.textHash,
                    embedding = analysis.embedding,
                    keywords = analysis.keywords,
                    extractedDates = analysis.extractedDates,
                    extractedEntities = analysis.extractedEntities,
                    collectionId = col?.id,
                    suggestedCollectionName = analysis.suggestedCollectionName,
                    isFavorite = false,
                    aiStatus = AiProcessingStatus.INDEXED_BASIC,
                    createdAt = now,
                    updatedAt = now
                )
                savedIds.add(memoryDao.insert(item.toEntity()))
            }
        }
        savedIds
    }

    suspend fun saveQuickNote(titleInput: String, body: String): Long = withContext(Dispatchers.IO) {
        val url = extractFirstUrl(body)
        val analysis = intelligence.analyze(
            rawText = body,
            ocrText = "",
            accessibilityText = "",
            sourceAppName = "Memo Quick Note",
            sourceUrl = url,
            explicitType = MemoryType.TEXT_SNIPPET,
            hasImage = false
        )
        val col = collectionDao.getByName(analysis.suggestedCollectionName)
        val now = System.currentTimeMillis()
        val item = MemoryItem(
            title = titleInput.trim().ifBlank { analysis.title },
            summary = analysis.summary,
            rawText = body,
            ocrText = "",
            accessibilityText = "",
            sourceAppName = "Memo Quick Note",
            sourcePackage = context.packageName,
            sourceUrl = url,
            memoryType = MemoryType.TEXT_SNIPPET,
            imagePath = null,
            thumbnailPath = null,
            imageHash = null,
            textHash = analysis.textHash,
            embedding = analysis.embedding,
            keywords = analysis.keywords,
            extractedDates = analysis.extractedDates,
            extractedEntities = analysis.extractedEntities,
            collectionId = col?.id,
            suggestedCollectionName = analysis.suggestedCollectionName,
            isFavorite = false,
            aiStatus = AiProcessingStatus.INDEXED_BASIC,
            createdAt = now,
            updatedAt = now
        )
        memoryDao.insert(item.toEntity())
    }

    suspend fun searchMemories(filter: SearchFilter): List<SearchResult> = withContext(Dispatchers.IO) {
        val all = memoryDao.getAllActiveOnce().map { it.toDomain() }
        val ftsQuery = searchEngine.buildFtsQuery(filter.query)
        val ftsIds = if (ftsQuery.isNotBlank()) {
            runCatching { memoryDao.searchFts(ftsQuery).map { it.id }.toSet() }.getOrDefault(emptySet())
        } else {
            emptySet()
        }
        searchEngine.search(filter.query, filter, all, ftsIds)
    }

    suspend fun getFtsMatchedIds(query: String): Set<Long> = withContext(Dispatchers.IO) {
        val ftsQuery = searchEngine.buildFtsQuery(query)
        if (ftsQuery.isBlank()) return@withContext emptySet()
        runCatching { memoryDao.searchFts(ftsQuery).map { it.id }.toSet() }.getOrDefault(emptySet())
    }

    suspend fun toggleFavorite(id: Long, favorite: Boolean) {
        memoryDao.setFavorite(id, favorite, System.currentTimeMillis())
    }

    suspend fun updateTitleAndSummary(id: Long, title: String, summary: String) {
        memoryDao.updateTitleAndSummary(id, title.trim(), summary.trim(), System.currentTimeMillis())
    }

    suspend fun moveMemoriesToCollection(ids: List<Long>, collectionId: Long?) {
        if (ids.isEmpty()) return
        memoryDao.moveMemoriesToCollection(ids, collectionId, System.currentTimeMillis())
    }

    suspend fun softDeleteMemories(ids: List<Long>) {
        if (ids.isEmpty()) return
        memoryDao.setSoftDeleted(ids, deleted = true, updatedAt = System.currentTimeMillis())
    }

    suspend fun restoreMemories(ids: List<Long>) {
        if (ids.isEmpty()) return
        memoryDao.setSoftDeleted(ids, deleted = false, updatedAt = System.currentTimeMillis())
    }

    suspend fun permanentlyDeleteMemory(id: Long) = withContext(Dispatchers.IO) {
        val entity = memoryDao.getById(id)
        entity?.imagePath?.let { File(it).delete() }
        entity?.thumbnailPath?.let { File(it).delete() }
        memoryDao.deletePermanently(id)
    }

    suspend fun createCollection(name: String, description: String, accentHex: Long, iconKey: String = "folder"): Long {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return -1L
        val existing = collectionDao.getByName(cleanName)
        if (existing != null) return existing.id
        val nextSort = (collectionDao.getAllOnce().maxOfOrNull { it.sortOrder } ?: 0) + 1
        return collectionDao.insert(
            CollectionEntity(
                name = cleanName,
                description = description.trim(),
                accentColorHex = accentHex,
                iconKey = iconKey,
                isSystem = false,
                sortOrder = nextSort,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun renameCollection(id: Long, name: String, description: String) {
        collectionDao.rename(id, name.trim(), description.trim())
    }

    suspend fun mergeCollections(sourceId: Long, targetId: Long) {
        collectionDao.mergeCollections(sourceId, targetId, System.currentTimeMillis(), memoryDao)
    }

    suspend fun deleteCollection(id: Long) = withContext(Dispatchers.IO) {
        val affected = memoryDao.getAllActiveOnce().filter { it.collectionId == id }.map { it.id }
        if (affected.isNotEmpty()) {
            memoryDao.moveMemoriesToCollection(affected, null, System.currentTimeMillis())
        }
        collectionDao.deleteById(id)
    }

    suspend fun appendChatMessage(
        conversationId: String,
        role: ChatRole,
        content: String,
        referencedMemoryIds: List<Long>,
        isGroundedRetrievalOnly: Boolean
    ): Long {
        return chatDao.insert(
            ChatMessageEntity(
                conversationId = conversationId,
                role = role.name,
                content = content,
                referencedMemoryIdsJson = Json.encodeToString(referencedMemoryIds),
                isGroundedRetrievalOnly = isGroundedRetrievalOnly,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun clearChat(conversationId: String = "default") {
        chatDao.clearConversation(conversationId)
    }

    suspend fun exportBackupJson(targetUri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val collections = collectionDao.getAllOnce()
            val colNameById = collections.associate { it.id to it.name }
            val memories = memoryDao.getAllActiveOnce()
            val payload = BackupPayload(
                exportedAt = System.currentTimeMillis(),
                collections = collections.map {
                    BackupCollection(it.name, it.description, it.accentColorHex, it.iconKey, it.isSystem, it.sortOrder)
                },
                memories = memories.map {
                    BackupMemory(
                        title = it.title,
                        summary = it.summary,
                        rawText = it.rawText,
                        ocrText = it.ocrText,
                        accessibilityText = it.accessibilityText,
                        sourceAppName = it.sourceAppName,
                        sourcePackage = it.sourcePackage,
                        sourceUrl = it.sourceUrl,
                        memoryType = it.memoryType,
                        collectionName = it.collectionId?.let { cid -> colNameById[cid] },
                        isFavorite = it.isFavorite,
                        createdAt = it.createdAt
                    )
                }
            )
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                out.write(json.encodeToString(payload).toByteArray(Charsets.UTF_8))
            }
            true
        }.getOrElse { false }
    }

    suspend fun restoreBackupJson(sourceUri: Uri): Int = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.readText()
                ?: return@withContext 0
            val payload = json.decodeFromString<BackupPayload>(raw)
            for (c in payload.collections) {
                if (collectionDao.getByName(c.name) == null) {
                    collectionDao.insert(
                        CollectionEntity(
                            name = c.name,
                            description = c.description,
                            accentColorHex = c.accentColorHex,
                            iconKey = c.iconKey,
                            isSystem = c.isSystem,
                            sortOrder = c.sortOrder,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                }
            }
            val colMap = collectionDao.getAllOnce().associate { it.name to it.id }
            var imported = 0
            for (m in payload.memories) {
                val analysis = intelligence.analyze(
                    rawText = m.rawText,
                    ocrText = m.ocrText,
                    accessibilityText = m.accessibilityText,
                    sourceAppName = m.sourceAppName,
                    sourceUrl = m.sourceUrl,
                    explicitType = runCatching { MemoryType.valueOf(m.memoryType) }.getOrNull(),
                    hasImage = false
                )
                if (memoryDao.findExactDuplicate(analysis.textHash, null) != null) continue
                val entity = MemoryEntity(
                    title = m.title,
                    summary = m.summary,
                    rawText = m.rawText,
                    ocrText = m.ocrText,
                    accessibilityText = m.accessibilityText,
                    sourceAppName = m.sourceAppName,
                    sourcePackage = m.sourcePackage,
                    sourceUrl = m.sourceUrl,
                    memoryType = m.memoryType,
                    imagePath = null,
                    thumbnailPath = null,
                    imageHash = null,
                    textHash = analysis.textHash,
                    embeddingJson = Json.encodeToString(analysis.embedding.toList()),
                    keywordsJson = Json.encodeToString(analysis.keywords),
                    extractedDatesJson = Json.encodeToString(analysis.extractedDates),
                    extractedEntitiesJson = Json.encodeToString(analysis.extractedEntities),
                    collectionId = m.collectionName?.let { colMap[it] },
                    suggestedCollectionName = analysis.suggestedCollectionName,
                    isFavorite = m.isFavorite,
                    aiStatus = AiProcessingStatus.INDEXED_BASIC.name,
                    createdAt = m.createdAt,
                    updatedAt = System.currentTimeMillis()
                )
                memoryDao.insert(entity)
                imported++
            }
            imported
        }.getOrElse { 0 }
    }

    suspend fun calculateStorageUsageBytes(): Long = withContext(Dispatchers.IO) {
        val capturesSize = capturesDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val thumbsSize = thumbsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val modelsSize = File(context.filesDir, "models").walkTopDown().filter { it.isFile }.sumOf { it.length() }
        capturesSize + thumbsSize + modelsSize
    }

    suspend fun clearAllMemoriesAndMedia() = withContext(Dispatchers.IO) {
        memoryDao.deleteAll()
        capturesDir.deleteRecursively()
        thumbsDir.deleteRecursively()
    }

    private fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        return Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
            .find(text)
            ?.value
            ?.trimEnd('.', ',', ')')
    }

    private fun createThumbnailBitmap(source: Bitmap, maxWidth: Int): Bitmap {
        if (source.width <= maxWidth) return source
        val ratio = maxWidth.toFloat() / source.width.toFloat()
        val height = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, maxWidth, height, true)
    }
}
