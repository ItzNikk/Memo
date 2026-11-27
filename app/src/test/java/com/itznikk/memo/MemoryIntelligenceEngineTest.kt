package com.itznikk.memo

import com.itznikk.memo.ai.MemoryIntelligenceEngine
import com.itznikk.memo.domain.model.EntityKind
import com.itznikk.memo.domain.model.MemoryType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryIntelligenceEngineTest {

    @Test
    fun `extracts price, date, address, and classifies shopping memory`() {
        val sampleText = """
            Running Shoes Pro Max
            Price: $129.99 with free shipping
            Deliver to 420 Market Street
            Expected arrival Nov 28, 2026
        """.trimIndent()

        val result = MemoryIntelligenceEngine.analyze(
            rawText = sampleText,
            ocrText = "",
            accessibilityText = "",
            sourceAppName = "Shopping App",
            sourceUrl = "https://shop.example.com/shoes",
            explicitType = null,
            hasImage = true
        )

        assertEquals("Shopping", result.suggestedCollectionName)
        assertTrue(result.extractedEntities.any { it.kind == EntityKind.PRICE && it.value.contains("129.99") })
        assertTrue(result.extractedEntities.any { it.kind == EntityKind.DATE })
        assertTrue(result.extractedEntities.any { it.kind == EntityKind.ADDRESS })
        assertTrue(result.keywords.contains("shoes"))
    }

    @Test
    fun `semantic embeddings give higher cosine similarity to related concepts`() {
        val v1 = MemoryIntelligenceEngine.computeSemanticEmbedding("index fund investing portfolio dividend strategy")
        val v2 = MemoryIntelligenceEngine.computeSemanticEmbedding("article about long term stock investing and ETFs")
        val v3 = MemoryIntelligenceEngine.computeSemanticEmbedding("garlic butter pasta recipe with parmesan")

        val simRelated = MemoryIntelligenceEngine.cosineSimilarity(v1, v2)
        val simUnrelated = MemoryIntelligenceEngine.cosineSimilarity(v1, v3)

        assertTrue("Expected investing texts ($simRelated) > recipe ($simUnrelated)", simRelated > simUnrelated)
    }

    @Test
    fun `perceptual hash comparison detects close matches and rejects different hashes`() {
        val h1 = "0123456789abcdef"
        val h2 = "0123456789abcdee" // 1-bit difference
        val h3 = "fedcba9876543210"

        assertTrue(MemoryIntelligenceEngine.areHashesNearDuplicate(h1, h2))
        assertFalse(MemoryIntelligenceEngine.areHashesNearDuplicate(h1, h3))
    }

    @Test
    fun `text hash normalizes whitespace and casing`() {
        val a = MemoryIntelligenceEngine.computeTextHash("Hello   Memo   World")
        val b = MemoryIntelligenceEngine.computeTextHash("hello memo world")
        val c = MemoryIntelligenceEngine.computeTextHash("different content")

        assertEquals(a, b)
        assertNotEquals(a, c)
    }
}
