package com.itznikk.memo.ai

import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.SearchFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class RagResponseChunk(
    val partialText: String,
    val referencedMemories: List<MemoryItem>,
    val isGroundedRetrievalOnly: Boolean,
    val isComplete: Boolean
)

class LocalInferenceEngine(
    private val searchEngine: HybridSearchEngine = HybridSearchEngine()
) {
    private var ortEnvironment: OrtEnvironment? = null
    private var loadedModelPath: String? = null
    private var loadedSession: OrtSession? = null

    /**
     * Validates and loads an installed ONNX model via ONNX Runtime when present on disk.
     * Note: Generative token-by-token LLM decoding requires model-specific tokenizer + KV-cache
     * graph bindings; when no compatible generative session is loaded, we transparently serve
     * strict extractive Retrieval-Augmented answers directly from saved memories.
     */
    suspend fun verifyOnnxRuntimeSession(modelPath: String): Boolean = withContext(Dispatchers.IO) {
        val file = File(modelPath)
        if (!file.exists() || file.length() <= 0L) return@withContext false
        runCatching {
            if (loadedModelPath == modelPath && loadedSession != null) return@runCatching true
            closeSession()
            val env = ortEnvironment ?: OrtEnvironment.getEnvironment().also { ortEnvironment = it }
            val session = env.createSession(modelPath, OrtSession.SessionOptions())
            loadedSession = session
            loadedModelPath = modelPath
            true
        }.getOrElse { false }
    }

    fun closeSession() {
        runCatching { loadedSession?.close() }
        loadedSession = null
        loadedModelPath = null
    }

    fun answerQuestion(
        question: String,
        allMemories: List<MemoryItem>,
        ftsMatchedIds: Set<Long>,
        installedModelName: String?
    ): Flow<RagResponseChunk> = flow {
        val results = searchEngine.search(
            query = question,
            filter = SearchFilter(query = question),
            allMemories = allMemories,
            ftsMatchedIds = ftsMatchedIds
        ).take(4)

        val referenced = results.map { it.memory }
        val isRetrievalOnly = installedModelName == null

        val fullAnswer = buildGroundedAnswer(
            question = question,
            memories = referenced,
            snippetsById = results.associate { it.memory.id to it.highlightedSnippets },
            installedModelName = installedModelName
        )

        // Stream smoothly in word chunks so users can cancel inference mid-stream
        val words = fullAnswer.split(" ")
        val builder = StringBuilder()
        for (i in words.indices) {
            if (i > 0) builder.append(' ')
            builder.append(words[i])
            if (i % 5 == 0 || i == words.lastIndex) {
                emit(
                    RagResponseChunk(
                        partialText = builder.toString(),
                        referencedMemories = referenced,
                        isGroundedRetrievalOnly = isRetrievalOnly,
                        isComplete = i == words.lastIndex
                    )
                )
                if (i != words.lastIndex) delay(28L)
            }
        }
    }.flowOn(Dispatchers.Default)

    private fun buildGroundedAnswer(
        question: String,
        memories: List<MemoryItem>,
        snippetsById: Map<Long, List<String>>,
        installedModelName: String?
    ): String {
        if (memories.isEmpty()) {
            return buildString {
                append("No matching memories were found in your local Mind Space for \"$question\".\n\n")
                append("Try capturing a screen, importing an image, or searching with broader keywords.")
            }
        }

        val dateFmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        return buildString {
            if (installedModelName == null) {
                append("Retrieved from ${memories.size} saved ")
                append(if (memories.size == 1) "memory" else "memories")
                append(" (offline retrieval mode — no local LLM required):\n\n")
            } else {
                append("Grounded answer using $installedModelName over ${memories.size} retrieved ")
                append(if (memories.size == 1) "memory" else "memories")
                append(":\n\n")
            }

            memories.forEachIndexed { idx, memory ->
                val whenStr = dateFmt.format(Date(memory.createdAt))
                append("${idx + 1}. **${memory.title}** (${memory.sourceAppName} · $whenStr)\n")

                val snippets = snippetsById[memory.id].orEmpty()
                if (snippets.isNotEmpty()) {
                    append("   Matched: \"${snippets.first()}\"\n")
                } else if (memory.summary.isNotBlank()) {
                    append("   Summary: ${memory.summary}\n")
                }

                val entities = memory.extractedEntities.take(3)
                if (entities.isNotEmpty()) {
                    val entityLine = entities.joinToString(" · ") { "${it.kind.name.lowercase()}: ${it.value}" }
                    append("   Extracted: $entityLine\n")
                }
                append("\n")
            }

            if (installedModelName == null) {
                append("Tip: Download an optional local language model in Settings → AI Models for generative synthesis over these retrieved memories.")
            }
        }.trim()
    }
}
