package com.itznikk.memo.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.itznikk.memo.data.local.entity.ChatMessageEntity
import com.itznikk.memo.data.local.entity.CollectionEntity
import com.itznikk.memo.data.local.entity.DownloadedModelEntity
import com.itznikk.memo.data.local.entity.MemoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {

    @Query("SELECT * FROM memories WHERE is_deleted = 0 ORDER BY created_at DESC")
    fun observeAllActive(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE is_deleted = 0 AND is_favorite = 1 ORDER BY created_at DESC")
    fun observeFavorites(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE is_deleted = 0 AND collection_id = :collectionId ORDER BY created_at DESC")
    fun observeByCollection(collectionId: Long): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE is_deleted = 0 AND ai_status IN ('PENDING', 'PROCESSING') ORDER BY created_at DESC")
    fun observeProcessing(): Flow<List<MemoryEntity>>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<MemoryEntity?>

    @Query("SELECT * FROM memories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): MemoryEntity?

    @Query("SELECT * FROM memories WHERE is_deleted = 0 ORDER BY created_at DESC")
    suspend fun getAllActiveOnce(): List<MemoryEntity>

    @Query("SELECT * FROM memories ORDER BY created_at DESC")
    suspend fun getAllIncludingDeletedOnce(): List<MemoryEntity>

    @Query("SELECT * FROM memories WHERE is_deleted = 0 AND (text_hash = :textHash OR (:imageHash IS NOT NULL AND image_hash = :imageHash)) LIMIT 1")
    suspend fun findExactDuplicate(textHash: String, imageHash: String?): MemoryEntity?

    @Query(
        """
        SELECT memories.* FROM memories
        JOIN memories_fts ON memories.id = memories_fts.rowid
        WHERE memories.is_deleted = 0 AND memories_fts MATCH :ftsQuery
        ORDER BY memories.created_at DESC
        LIMIT :limit
        """
    )
    suspend fun searchFts(ftsQuery: String, limit: Int = 80): List<MemoryEntity>

    @Query("SELECT DISTINCT source_app_name, source_package FROM memories WHERE is_deleted = 0 AND source_package != '' ORDER BY source_app_name ASC")
    fun observeDistinctSources(): Flow<List<SourceAppTuple>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: MemoryEntity): Long

    @Update
    suspend fun update(entity: MemoryEntity)

    @Query("UPDATE memories SET is_favorite = :favorite, updated_at = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("UPDATE memories SET collection_id = :collectionId, updated_at = :updatedAt WHERE id IN (:ids)")
    suspend fun moveMemoriesToCollection(ids: List<Long>, collectionId: Long?, updatedAt: Long)

    @Query("UPDATE memories SET title = :title, summary = :summary, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateTitleAndSummary(id: Long, title: String, summary: String, updatedAt: Long)

    @Query("UPDATE memories SET is_deleted = :deleted, updated_at = :updatedAt WHERE id IN (:ids)")
    suspend fun setSoftDeleted(ids: List<Long>, deleted: Boolean, updatedAt: Long)

    @Query("DELETE FROM memories WHERE id = :id")
    suspend fun deletePermanently(id: Long)

    @Query("DELETE FROM memories WHERE is_deleted = 1")
    suspend fun purgeDeleted()

    @Query("DELETE FROM memories")
    suspend fun deleteAll()
}

data class SourceAppTuple(
    val source_app_name: String,
    val source_package: String
)

@Dao
interface CollectionDao {

    @Query("SELECT * FROM collections ORDER BY sort_order ASC, name ASC")
    fun observeAll(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY sort_order ASC, name ASC")
    suspend fun getAllOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collections WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun getByName(name: String): CollectionEntity?

    @Query("SELECT * FROM collections WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CollectionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: CollectionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<CollectionEntity>)

    @Update
    suspend fun update(entity: CollectionEntity)

    @Query("UPDATE collections SET name = :name, description = :description WHERE id = :id")
    suspend fun rename(id: Long, name: String, description: String)

    @Query("DELETE FROM collections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Transaction
    suspend fun mergeCollections(sourceId: Long, targetId: Long, updatedAt: Long, memoryDao: MemoryDao) {
        if (sourceId == targetId) return
        val activeMemories = memoryDao.getAllActiveOnce().filter { it.collectionId == sourceId }.map { it.id }
        if (activeMemories.isNotEmpty()) {
            memoryDao.moveMemoriesToCollection(activeMemories, targetId, updatedAt)
        }
        deleteById(sourceId)
    }
}

@Dao
interface ChatDao {

    @Query("SELECT * FROM chat_messages WHERE conversation_id = :conversationId ORDER BY created_at ASC")
    fun observeConversation(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE conversation_id = :conversationId ORDER BY created_at ASC")
    suspend fun getConversationOnce(conversationId: String): List<ChatMessageEntity>

    @Insert
    suspend fun insert(entity: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE conversation_id = :conversationId")
    suspend fun clearConversation(conversationId: String)
}

@Dao
interface ModelDao {

    @Query("SELECT * FROM downloaded_models ORDER BY installed_at DESC")
    fun observeInstalled(): Flow<List<DownloadedModelEntity>>

    @Query("SELECT * FROM downloaded_models WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadedModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadedModelEntity)

    @Query("DELETE FROM downloaded_models WHERE id = :id")
    suspend fun deleteById(id: String)
}
