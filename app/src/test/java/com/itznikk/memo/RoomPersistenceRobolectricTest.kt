package com.itznikk.memo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.itznikk.memo.data.local.MemoDatabase
import com.itznikk.memo.data.local.entity.CollectionEntity
import com.itznikk.memo.data.local.entity.MemoryEntity
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RoomPersistenceRobolectricTest {

    private lateinit var db: MemoDatabase

    @Before
    fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, MemoDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `inserts memory, searches via FTS4, and merges collections`() = runTest {
        val colA = db.collectionDao().insert(
            CollectionEntity(
                name = "Finance",
                description = "",
                accentColorHex = 0xFF7CF7D4L,
                iconKey = "work",
                isSystem = false,
                sortOrder = 1,
                createdAt = 1L
            )
        )
        val colB = db.collectionDao().insert(
            CollectionEntity(
                name = "Investing",
                description = "",
                accentColorHex = 0xFF63B3FFL,
                iconKey = "star",
                isSystem = false,
                sortOrder = 2,
                createdAt = 2L
            )
        )

        val memId = db.memoryDao().insert(
            MemoryEntity(
                title = "Index Fund Allocation Guide",
                summary = "Low cost ETF diversification",
                rawText = "Vanguard ETF portfolio rebalancing strategy",
                ocrText = "",
                accessibilityText = "",
                sourceAppName = "Chrome",
                sourcePackage = "com.android.chrome",
                sourceUrl = "https://example.com/investing",
                memoryType = "ARTICLE",
                imagePath = null,
                thumbnailPath = null,
                imageHash = null,
                textHash = "hash1",
                embeddingJson = "[]",
                keywordsJson = "[\"etf\",\"investing\"]",
                extractedDatesJson = "[]",
                extractedEntitiesJson = "[]",
                collectionId = colA,
                suggestedCollectionName = "Research",
                isFavorite = false,
                aiStatus = "INDEXED_BASIC",
                createdAt = 1000L,
                updatedAt = 1000L
            )
        )

        val ftsHits = db.memoryDao().searchFts("rebalancing*")
        assertEquals(1, ftsHits.size)
        assertEquals(memId, ftsHits.first().id)

        db.collectionDao().mergeCollections(colA, colB, 2000L, db.memoryDao())
        val updated = db.memoryDao().getById(memId)
        assertEquals(colB, updated?.collectionId)

        db.memoryDao().setSoftDeleted(listOf(memId), true, 3000L)
        assertTrue(db.memoryDao().getAllActiveOnce().isEmpty())
        db.memoryDao().setSoftDeleted(listOf(memId), false, 4000L)
        assertEquals(1, db.memoryDao().getAllActiveOnce().size)
    }
}
