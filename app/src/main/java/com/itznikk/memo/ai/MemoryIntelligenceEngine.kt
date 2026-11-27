package com.itznikk.memo.ai

import android.graphics.Bitmap
import android.graphics.Color
import com.itznikk.memo.domain.model.EntityKind
import com.itznikk.memo.domain.model.ExtractedEntity
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import java.security.MessageDigest
import kotlin.math.abs
import kotlin.math.sqrt

data class IntelligenceAnalysis(
    val title: String,
    val summary: String,
    val keywords: List<String>,
    val extractedDates: List<String>,
    val extractedEntities: List<ExtractedEntity>,
    val inferredType: MemoryType,
    val suggestedCollectionName: String,
    val embedding: FloatArray,
    val textHash: String
)

object MemoryIntelligenceEngine {

    const val EMBEDDING_DIM = 128

    private val stopWords = setOf(
        "the", "and", "for", "that", "this", "with", "from", "your", "have", "are", "was", "were",
        "will", "been", "they", "them", "their", "what", "when", "where", "which", "about", "into",
        "more", "some", "could", "would", "should", "just", "than", "then", "also", "only", "very",
        "here", "there", "these", "those", "you", "all", "can", "not", "but", "out", "use", "how",
        "has", "had", "did", "does", "its", "our", "who", "why", "one", "two", "new", "now", "see",
        "get", "got", "back", "home", "search", "share", "menu", "settings", "close", "cancel", "ok",
        "http", "https", "www", "com"
    )

    private val collectionRules: LinkedHashMap<String, List<String>> = linkedMapOf(
        "Study Materials" to listOf(
            "exam", "lecture", "chapter", "definition", "formula", "equation", "syllabus", "quiz",
            "homework", "assignment", "accounting", "calculus", "biology", "chemistry", "physics",
            "flashcard", "notes", "theorem", "university", "course", "study", "question"
        ),
        "Research" to listOf(
            "paper", "abstract", "benchmark", "methodology", "arxiv", "analysis", "dataset",
            "architecture", "investing", "portfolio", "equity", "dividend", "etf", "macro",
            "report", "whitepaper", "statistics", "experiment", "hypothesis"
        ),
        "Shopping" to listOf(
            "price", "cart", "checkout", "buy", "discount", "coupon", "shipping", "delivery",
            "shoes", "sneakers", "jacket", "laptop", "review", "wishlist", "order", "sale", "brand",
            "usd", "inr", "eur", "$"
        ),
        "Travel" to listOf(
            "flight", "boarding", "hotel", "itinerary", "airport", "terminal", "gate", "train",
            "reservation", "check-in", "passport", "map", "directions", "trip", "museum", "beach"
        ),
        "Recipes" to listOf(
            "recipe", "ingredients", "tablespoon", "teaspoon", "bake", "simmer", "preheat",
            "oven", "cups", "grams", "minutes", "garlic", "onion", "pasta", "salad", "sauce", "cook"
        ),
        "Work" to listOf(
            "meeting", "agenda", "deadline", "sprint", "ticket", "jira", "invoice", "proposal",
            "client", "deliverable", "roadmap", "standup", "quarter", "presentation", "email"
        ),
        "Important Info" to listOf(
            "confirmation", "tracking", "reference", "address", "appointment", "warranty",
            "policy", "insurance", "verification", "receipt", "booking", "serial", "account"
        ),
        "Ideas" to listOf(
            "idea", "concept", "sketch", "inspiration", "quote", "design", "brainstorm",
            "mockup", "prototype", "story", "dream", "project"
        )
    )

    fun analyze(
        rawText: String,
        ocrText: String,
        accessibilityText: String,
        sourceAppName: String,
        sourceUrl: String?,
        explicitType: MemoryType?,
        hasImage: Boolean
    ): IntelligenceAnalysis {
        val combined = listOf(rawText, ocrText, accessibilityText)
            .filter { it.isNotBlank() }
            .joinToString("\n")
            .trim()

        val entities = extractEntities(combined, sourceUrl)
        val dates = entities.filter { it.kind == EntityKind.DATE }.map { it.value }.distinct()
        val keywords = extractKeywords(combined, sourceUrl, limit = 10)
        val inferredType = explicitType ?: classifyMemoryType(combined, sourceAppName, sourceUrl, hasImage)
        val suggestedCollection = suggestCollectionName(combined, sourceUrl, sourceAppName, keywords, entities)
        val title = generateTitle(combined, sourceAppName, sourceUrl, inferredType, entities, keywords)
        val summary = generateSummary(combined, entities, sourceAppName)
        val embedding = computeSemanticEmbedding("$title\n$summary\n${keywords.joinToString(" ")}\n$combined")
        val textHash = computeTextHash(combined.ifBlank { "$sourceAppName:${sourceUrl.orEmpty()}:$title" })

        return IntelligenceAnalysis(
            title = title,
            summary = summary,
            keywords = keywords,
            extractedDates = dates,
            extractedEntities = entities,
            inferredType = inferredType,
            suggestedCollectionName = suggestedCollection,
            embedding = embedding,
            textHash = textHash
        )
    }

    fun generateTitle(
        text: String,
        sourceAppName: String,
        sourceUrl: String?,
        type: MemoryType,
        entities: List<ExtractedEntity>,
        keywords: List<String>
    ): String {
        val candidateLine = text.lineSequence()
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .firstOrNull { line ->
                line.length in 6..90 &&
                    !line.startsWith("http", ignoreCase = true) &&
                    line.count { it.isLetterOrDigit() } >= 4
            }

        if (candidateLine != null) {
            return if (candidateLine.length > 64) {
                candidateLine.take(61).trimEnd() + "..."
            } else {
                candidateLine
            }
        }

        if (!sourceUrl.isNullOrBlank()) {
            val host = sourceUrl.removePrefix("https://").removePrefix("http://")
                .substringBefore("/")
                .removePrefix("www.")
            if (host.isNotBlank()) {
                return "${type.label} from $host"
            }
        }

        val price = entities.firstOrNull { it.kind == EntityKind.PRICE }?.value
        if (price != null && keywords.isNotEmpty()) {
            return "${keywords.first().replaceFirstChar { it.uppercase() }} ($price)"
        }

        val appLabel = sourceAppName.ifBlank { "Device" }
        return if (keywords.isNotEmpty()) {
            "${keywords.take(2).joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }} · $appLabel"
        } else {
            "${type.label} from $appLabel"
        }
    }

    fun generateSummary(
        text: String,
        entities: List<ExtractedEntity>,
        sourceAppName: String
    ): String {
        if (text.isBlank()) {
            return if (sourceAppName.isNotBlank()) {
                "Visual capture from $sourceAppName."
            } else {
                "Visual memory saved to Mind Space."
            }
        }
        val sentences = text
            .replace("\n", " ")
            .replace(Regex("\\s+"), " ")
            .split(Regex("(?<=[.!?])\\s+"))
            .map { it.trim() }
            .filter { it.length >= 16 }

        val core = when {
            sentences.size >= 2 -> "${sentences[0]} ${sentences[1]}".take(210)
            sentences.size == 1 -> sentences[0].take(210)
            else -> text.replace("\n", " ").replace(Regex("\\s+"), " ").trim().take(210)
        }

        val highlightTags = buildList {
            entities.firstOrNull { it.kind == EntityKind.PRICE }?.let { add(it.value) }
            entities.firstOrNull { it.kind == EntityKind.DATE }?.let { add(it.value) }
            entities.firstOrNull { it.kind == EntityKind.ADDRESS }?.let { add(it.value) }
        }

        return if (highlightTags.isNotEmpty() && core.length < 150) {
            "$core (${highlightTags.joinToString(" · ")})"
        } else if (core.length >= 210) {
            core.trimEnd() + "..."
        } else {
            core
        }
    }

    fun extractKeywords(text: String, sourceUrl: String? = null, limit: Int = 8): List<String> {
        val combined = if (!sourceUrl.isNullOrBlank()) "$text $sourceUrl" else text
        val tokens = Regex("[a-zA-Z][a-zA-Z0-9_-]{2,24}")
            .findAll(combined.lowercase())
            .map { it.value }
            .filter { it !in stopWords && !it.all { ch -> ch.isDigit() } }
            .toList()

        if (tokens.isEmpty()) return emptyList()
        val scores = HashMap<String, Double>()
        tokens.forEachIndexed { index, token ->
            val positionBoost = if (index < 12) 1.45 else 1.0
            scores[token] = (scores[token] ?: 0.0) + positionBoost
        }
        return scores.entries
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key }
    }

    fun extractEntities(text: String, sourceUrl: String? = null): List<ExtractedEntity> {
        val found = LinkedHashSet<ExtractedEntity>()
        val source = if (!sourceUrl.isNullOrBlank()) "$text\n$sourceUrl" else text

        val urlRegex = Regex("""https?://[^\s<>"]+""", RegexOption.IGNORE_CASE)
        urlRegex.findAll(source).take(4).forEach {
            found.add(ExtractedEntity(EntityKind.URL, it.value.trimEnd('.', ',', ')')))
        }

        val priceRegex = Regex("""(?:\$|€|£|₹)\s?\d[\d,]*(?:\.\d{1,2})?|\b\d[\d,]*(?:\.\d{2})\s?(?:USD|EUR|INR|GBP)\b""")
        priceRegex.findAll(source).take(4).forEach {
            found.add(ExtractedEntity(EntityKind.PRICE, it.value.trim()))
        }

        val dateRegex = Regex(
            """\b(?:\d{4}-\d{2}-\d{2}|\d{1,2}/\d{1,2}/\d{2,4}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+\d{1,2}(?:,\s*\d{4})?|tomorrow|today|next\s+(?:Monday|Tuesday|Wednesday|Thursday|Friday|Saturday|Sunday)|\d{1,2}:\d{2}\s?(?:AM|PM))\b""",
            RegexOption.IGNORE_CASE
        )
        dateRegex.findAll(source).take(5).forEach {
            found.add(ExtractedEntity(EntityKind.DATE, it.value.trim()))
        }

        val addressRegex = Regex(
            """\b\d{1,5}\s+[A-Z][a-zA-Z0-9.\s]{2,28}\s(?:St|Street|Ave|Avenue|Rd|Road|Blvd|Boulevard|Ln|Lane|Dr|Drive|Way|Pl|Place)\b\.?"""
        )
        addressRegex.findAll(source).take(3).forEach {
            found.add(ExtractedEntity(EntityKind.ADDRESS, it.value.trim()))
        }

        val emailRegex = Regex("""[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}""")
        emailRegex.findAll(source).take(3).forEach {
            found.add(ExtractedEntity(EntityKind.EMAIL, it.value.trim()))
        }

        val taskRegex = Regex("""(?im)^(?:[-*\[\]\s]*)(?:TODO|Follow up|Remind|Buy|Call|Submit|Review|Prepare|Pay)\b[^\n]{4,70}""")
        taskRegex.findAll(source).take(4).forEach {
            found.add(ExtractedEntity(EntityKind.TASK, it.value.trim()))
        }

        return found.toList()
    }

    fun classifyMemoryType(
        text: String,
        sourceAppName: String,
        sourceUrl: String?,
        hasImage: Boolean
    ): MemoryType {
        val lowerApp = sourceAppName.lowercase()
        val lowerText = text.lowercase()
        return when {
            !sourceUrl.isNullOrBlank() && text.length > 350 -> MemoryType.ARTICLE
            !sourceUrl.isNullOrBlank() -> MemoryType.WEBSITE
            lowerApp.contains("docs") || lowerApp.contains("pdf") || lowerApp.contains("drive") ||
                lowerText.contains("invoice") || lowerText.contains("syllabus") -> MemoryType.DOCUMENT
            !hasImage && text.isNotBlank() -> MemoryType.TEXT_SNIPPET
            hasImage -> MemoryType.SCREENSHOT
            else -> MemoryType.SHARED
        }
    }

    fun suggestCollectionName(
        text: String,
        sourceUrl: String?,
        sourceAppName: String,
        keywords: List<String>,
        entities: List<ExtractedEntity>
    ): String {
        val hay = "$text ${sourceUrl.orEmpty()} $sourceAppName ${keywords.joinToString(" ")}".lowercase()
        var bestName = "Ideas"
        var bestScore = 0

        for ((collectionName, triggers) in collectionRules) {
            var score = 0
            for (trigger in triggers) {
                if (hay.contains(trigger)) {
                    score += if (trigger.length >= 6) 2 else 1
                }
            }
            if (collectionName == "Shopping" && entities.any { it.kind == EntityKind.PRICE }) {
                score += 2
            }
            if (collectionName == "Important Info" && entities.any { it.kind == EntityKind.ADDRESS || it.kind == EntityKind.DATE }) {
                score += 1
            }
            if (score > bestScore) {
                bestScore = score
                bestName = collectionName
            }
        }
        return if (bestScore > 0) bestName else "Important Info"
    }

    fun computeSemanticEmbedding(text: String, dimensions: Int = EMBEDDING_DIM): FloatArray {
        val vector = FloatArray(dimensions)
        val normalized = text.lowercase().replace(Regex("[^a-z0-9\\s]"), " ")
        val words = normalized.split(Regex("\\s+")).filter { it.length >= 2 && it !in stopWords }
        if (words.isEmpty()) return vector

        for (i in words.indices) {
            val w = words[i]
            addHashedFeature(vector, w, 1.0f)
            if (i + 1 < words.size) {
                addHashedFeature(vector, "${w}_${words[i + 1]}", 1.25f)
            }
            if (w.length >= 4) {
                for (c in 0..w.length - 3) {
                    addHashedFeature(vector, "#${w.substring(c, c + 3)}", 0.35f)
                }
            }
        }

        // Add semantic cluster signals for cross-word matching (e.g. sneakers <-> shoes)
        val synonymGroups = listOf(
            listOf("shoe", "shoes", "sneaker", "sneakers", "footwear", "boots"),
            listOf("invest", "investing", "stock", "stocks", "etf", "portfolio", "finance", "dividend"),
            listOf("recipe", "cook", "cooking", "ingredient", "ingredients", "meal", "bake"),
            listOf("travel", "flight", "hotel", "trip", "boarding", "airport", "vacation"),
            listOf("address", "street", "avenue", "location", "directions", "map"),
            listOf("study", "exam", "accounting", "question", "questions", "quiz", "lecture")
        )
        val wordSet = words.toSet()
        synonymGroups.forEachIndexed { idx, group ->
            if (group.any { it in wordSet }) {
                val bucket = (idx * 7) % dimensions
                vector[bucket] += 2.2f
            }
        }

        return l2Normalize(vector)
    }

    private fun addHashedFeature(vector: FloatArray, feature: String, weight: Float) {
        val h = feature.hashCode()
        val idx = (h and 0x7fffffff) % vector.size
        val sign = if (((h ushr 31) and 1) == 0) 1f else -1f
        vector[idx] += sign * weight
    }

    fun l2Normalize(vector: FloatArray): FloatArray {
        var sumSq = 0f
        for (v in vector) sumSq += v * v
        if (sumSq <= 1e-8f) return vector
        val invNorm = 1f / sqrt(sumSq)
        for (i in vector.indices) vector[i] *= invNorm
        return vector
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || b.isEmpty() || a.size != b.size) return 0f
        var dot = 0f
        for (i in a.indices) dot += a[i] * b[i]
        return dot.coerceIn(-1f, 1f)
    }

    fun computeTextHash(text: String): String {
        val normalized = text.lowercase().replace(Regex("\\s+"), " ").trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    /**
     * Computes a 64-bit perceptual difference hash (dHash) on a 9x8 luminance grid.
     */
    fun computePerceptualHash(bitmap: Bitmap): String {
        val scaled = Bitmap.createScaledBitmap(bitmap, 9, 8, true)
        var hash = 0L
        var bit = 0
        for (y in 0 until 8) {
            for (x in 0 until 8) {
                val left = luminance(scaled.getPixel(x, y))
                val right = luminance(scaled.getPixel(x + 1, y))
                if (left > right) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        if (scaled != bitmap) scaled.recycle()
        return java.lang.Long.toHexString(hash).padStart(16, '0')
    }

    fun areHashesNearDuplicate(hashA: String?, hashB: String?, maxHammingDistance: Int = 6): Boolean {
        if (hashA.isNullOrBlank() || hashB.isNullOrBlank() || hashA.length != hashB.length) return false
        val a = hashA.toULongOrNull(16) ?: return false
        val b = hashB.toULongOrNull(16) ?: return false
        val diff = (a xor b).countOneBits()
        return diff <= maxHammingDistance
    }

    fun findRelatedMemories(target: MemoryItem, candidates: List<MemoryItem>, limit: Int = 4): List<MemoryItem> {
        val targetKeywords = target.keywords.toSet()
        return candidates
            .asSequence()
            .filter { it.id != target.id && !it.isDeleted }
            .map { candidate ->
                val vecScore = cosineSimilarity(target.embedding, candidate.embedding).coerceAtLeast(0f)
                val sharedKeywords = targetKeywords.intersect(candidate.keywords.toSet()).size
                val sameCollectionBoost = if (target.collectionId != null && target.collectionId == candidate.collectionId) 0.15f else 0f
                val totalScore = vecScore * 0.65f + (sharedKeywords * 0.12f) + sameCollectionBoost
                candidate to totalScore
            }
            .filter { it.second >= 0.22f }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
            .toList()
    }

    private fun luminance(color: Int): Int {
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)
        return (299 * r + 587 * g + 114 * b) / 1000
    }
}
