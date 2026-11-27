package com.itznikk.memo.ai

import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.domain.model.SearchFilter
import com.itznikk.memo.domain.model.SearchResult
import java.util.Calendar

data class ParsedNaturalQuery(
    val coreTerms: List<String>,
    val inferredFromEpochMs: Long? = null,
    val inferredToEpochMs: Long? = null,
    val inferredType: MemoryType? = null
)

class HybridSearchEngine(
    private val intelligence: MemoryIntelligenceEngine = MemoryIntelligenceEngine
) {

    fun search(
        query: String,
        filter: SearchFilter,
        allMemories: List<MemoryItem>,
        ftsMatchedIds: Set<Long>,
        nowMs: Long = System.currentTimeMillis()
    ): List<SearchResult> {
        val parsed = parseNaturalQuery(query, nowMs)
        val effectiveFrom = filter.fromEpochMs ?: parsed.inferredFromEpochMs
        val effectiveTo = filter.toEpochMs ?: parsed.inferredToEpochMs
        val effectiveType = filter.memoryType ?: parsed.inferredType

        val filtered = allMemories.asSequence()
            .filter { !it.isDeleted }
            .filter { item -> !filter.favoritesOnly || item.isFavorite }
            .filter { item -> filter.collectionId == null || item.collectionId == filter.collectionId }
            .filter { item -> filter.sourcePackage == null || item.sourcePackage == filter.sourcePackage }
            .filter { item -> effectiveType == null || item.memoryType == effectiveType }
            .filter { item -> effectiveFrom == null || item.createdAt >= effectiveFrom }
            .filter { item -> effectiveTo == null || item.createdAt <= effectiveTo }
            .toList()

        if (query.isBlank() && parsed.coreTerms.isEmpty()) {
            return filtered
                .sortedByDescending { it.createdAt }
                .map { SearchResult(it, 1.0f, emptyList(), "Filtered match") }
        }

        val queryTextForEmbedding = parsed.coreTerms.joinToString(" ").ifBlank { query }
        val queryEmbedding = intelligence.computeSemanticEmbedding(queryTextForEmbedding)

        return filtered.mapNotNull { item ->
            val hay = item.combinedSearchText.lowercase()
            val titleLower = item.title.lowercase()
            var score = 0f
            val reasons = mutableListOf<String>()

            if (item.id in ftsMatchedIds) {
                score += 0.42f
                reasons.add("Full-text match")
            }

            var termHits = 0
            for (term in parsed.coreTerms) {
                when {
                    titleLower.contains(term) -> {
                        score += 0.35f
                        termHits++
                    }
                    hay.contains(term) -> {
                        score += 0.22f
                        termHits++
                    }
                    item.keywords.any { kw -> kw.contains(term) || term.contains(kw) } -> {
                        score += 0.20f
                        termHits++
                    }
                }
            }

            val semantic = intelligence.cosineSimilarity(queryEmbedding, item.embedding).coerceAtLeast(0f)
            if (semantic > 0.16f) {
                score += semantic * 0.48f
                if (reasons.isEmpty()) reasons.add("Semantic match")
            }

            // Recency tie-breaker
            val ageDays = ((nowMs - item.createdAt).coerceAtLeast(0L) / 86_400_000.0).toFloat()
            score += (1f / (1f + ageDays * 0.1f)) * 0.05f

            if (parsed.coreTerms.isNotEmpty() && termHits == 0 && semantic < 0.20f && item.id !in ftsMatchedIds) {
                return@mapNotNull null
            }

            val snippets = extractSnippets(item.combinedSearchText, parsed.coreTerms)
            val reason = reasons.firstOrNull() ?: if (termHits > 0) "Keyword match" else "Related memory"
            SearchResult(
                memory = item,
                relevanceScore = score,
                highlightedSnippets = snippets,
                matchReason = reason
            )
        }.sortedByDescending { it.relevanceScore }
    }

    fun buildFtsQuery(rawQuery: String): String {
        val tokens = parseNaturalQuery(rawQuery).coreTerms
        if (tokens.isEmpty()) return ""
        return tokens.joinToString(" OR ") { token ->
            val sanitized = token.replace(Regex("[^a-zA-Z0-9_]"), "")
            if (sanitized.isNotBlank()) "$sanitized*" else ""
        }.trim()
    }

    fun parseNaturalQuery(rawQuery: String, nowMs: Long = System.currentTimeMillis()): ParsedNaturalQuery {
        val lower = rawQuery.lowercase().trim()
        if (lower.isBlank()) return ParsedNaturalQuery(emptyList())

        var fromMs: Long? = null
        var toMs: Long? = null

        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val startOfToday = cal.timeInMillis

        when {
            lower.contains("today") -> {
                fromMs = startOfToday
            }
            lower.contains("yesterday") -> {
                fromMs = startOfToday - 86_400_000L
                toMs = startOfToday - 1L
            }
            lower.contains("last week") || lower.contains("this week") -> {
                fromMs = startOfToday - (7L * 86_400_000L)
            }
            lower.contains("last month") || lower.contains("this month") -> {
                fromMs = startOfToday - (30L * 86_400_000L)
            }
        }

        val inferredType = when {
            lower.contains("screenshot") -> MemoryType.SCREENSHOT
            lower.contains("article") -> MemoryType.ARTICLE
            lower.contains("website") || lower.contains("link") -> MemoryType.WEBSITE
            lower.contains("document") || lower.contains("pdf") -> MemoryType.DOCUMENT
            else -> null
        }

        val conversationalFiller = setOf(
            "find", "show", "me", "the", "about", "that", "saved", "was", "looking", "at",
            "what", "where", "when", "which", "yesterday", "today", "last", "week", "month",
            "this", "in", "on", "for", "from", "my", "to", "a", "an", "is", "of", "and",
            "screenshot", "screenshots", "article", "articles", "memory", "memories", "note", "notes"
        )

        val coreTerms = Regex("[a-zA-Z0-9_-]{2,}")
            .findAll(lower)
            .map { it.value }
            .filter { it !in conversationalFiller }
            .distinct()
            .toList()

        return ParsedNaturalQuery(
            coreTerms = coreTerms,
            inferredFromEpochMs = fromMs,
            inferredToEpochMs = toMs,
            inferredType = inferredType
        )
    }

    fun extractSnippets(text: String, terms: List<String>, maxSnippets: Int = 2): List<String> {
        if (text.isBlank() || terms.isEmpty()) return emptyList()
        val lines = text.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        val matched = lines.filter { line ->
            val lower = line.lowercase()
            terms.any { lower.contains(it) }
        }
        return matched.take(maxSnippets).map { line ->
            if (line.length > 140) line.take(137) + "..." else line
        }
    }
}
