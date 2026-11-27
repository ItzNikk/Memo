package com.itznikk.memo

import com.itznikk.memo.ai.HybridSearchEngine
import com.itznikk.memo.ai.MemoryIntelligenceEngine
import com.itznikk.memo.domain.model.AiProcessingStatus
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.domain.model.SearchFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HybridSearchEngineTest {

    private val engine = HybridSearchEngine()

    @Test
    fun `parses natural language temporal and type expressions`() {
        val now = 1_764_260_000_000L
        val parsed = engine.parseNaturalQuery("Find the article about investing I saved last week", now)

        assertEquals(MemoryType.ARTICLE, parsed.inferredType)
        assertNotNull(parsed.inferredFromEpochMs)
        assertTrue(parsed.coreTerms.contains("investing"))
    }

    @Test
    fun `ranks matching memories accurately with snippets`() {
        val now = System.currentTimeMillis()
        val items = listOf(
            sampleMemory(
                id = 1L,
                title = "Accounting Practice Questions",
                text = "Balance sheet debit and credit accounting questions for chapter 4.",
                createdAt = now - 3600_000L
            ),
            sampleMemory(
                id = 2L,
                title = "Tomato Basil Pasta",
                text = "Simmer garlic, olive oil, and fresh tomatoes for 20 minutes.",
                createdAt = now - 7200_000L
            )
        )

        val results = engine.search(
            query = "Find my saved accounting questions",
            filter = SearchFilter(),
            allMemories = items,
            ftsMatchedIds = setOf(1L),
            nowMs = now
        )

        assertEquals(1, results.size)
        assertEquals(1L, results.first().memory.id)
        assertTrue(results.first().highlightedSnippets.isNotEmpty())
    }

    private fun sampleMemory(id: Long, title: String, text: String, createdAt: Long): MemoryItem {
        return MemoryItem(
            id = id,
            title = title,
            summary = text,
            rawText = text,
            ocrText = "",
            accessibilityText = "",
            sourceAppName = "Notes",
            sourcePackage = "com.example.notes",
            sourceUrl = null,
            memoryType = MemoryType.TEXT_SNIPPET,
            imagePath = null,
            thumbnailPath = null,
            imageHash = null,
            textHash = MemoryIntelligenceEngine.computeTextHash(text),
            embedding = MemoryIntelligenceEngine.computeSemanticEmbedding("$title $text"),
            keywords = MemoryIntelligenceEngine.extractKeywords(text),
            extractedDates = emptyList(),
            extractedEntities = emptyList(),
            collectionId = null,
            suggestedCollectionName = null,
            isFavorite = false,
            aiStatus = AiProcessingStatus.INDEXED_BASIC,
            createdAt = createdAt,
            updatedAt = createdAt
        )
    }
}
