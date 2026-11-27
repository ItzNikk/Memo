package com.itznikk.memo.ui

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.itznikk.memo.AppContainer
import com.itznikk.memo.ai.MemoryIntelligenceEngine
import com.itznikk.memo.capture.CaptureBridge
import com.itznikk.memo.capture.CaptureEvent
import com.itznikk.memo.data.local.dao.SourceAppTuple
import com.itznikk.memo.data.preferences.MemoSettings
import com.itznikk.memo.domain.model.ChatMessage
import com.itznikk.memo.domain.model.ChatRole
import com.itznikk.memo.domain.model.LocalModelStatus
import com.itznikk.memo.domain.model.MemoryCollection
import com.itznikk.memo.domain.model.MemoryItem
import com.itznikk.memo.domain.model.MemoryType
import com.itznikk.memo.domain.model.ModelInstallState
import com.itznikk.memo.domain.model.SearchFilter
import com.itznikk.memo.domain.model.SearchResult
import com.itznikk.memo.update.ReleaseUpdateMetadata
import com.itznikk.memo.update.UpdateUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class StreamingAnswerState(
    val isGenerating: Boolean = false,
    val partialText: String = "",
    val referencedMemories: List<MemoryItem> = emptyList(),
    val isGroundedRetrievalOnly: Boolean = true
)

@Immutable
data class MemoMainUiState(
    val memories: List<MemoryItem> = emptyList(),
    val favorites: List<MemoryItem> = emptyList(),
    val collections: List<MemoryCollection> = emptyList(),
    val distinctSources: List<SourceAppTuple> = emptyList(),
    val processingCount: Int = 0,
    val selectedMemoryIds: Set<Long> = emptySet(),
    val activeMemoryId: Long? = null,
    val activeCollectionId: Long? = null,
    val settings: MemoSettings = MemoSettings(),
    val accessibilityConnected: Boolean = false,
    val searchFilter: SearchFilter = SearchFilter(),
    val searchResults: List<SearchResult> = emptyList(),
    val isSearching: Boolean = false,
    val chatMessages: List<ChatMessage> = emptyList(),
    val streamingAnswer: StreamingAnswerState = StreamingAnswerState(),
    val models: List<LocalModelStatus> = emptyList(),
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val storageUsageBytes: Long = 0L
) {
    val activeMemory: MemoryItem?
        get() = memories.firstOrNull { it.id == activeMemoryId }

    val activeCollection: MemoryCollection?
        get() = collections.firstOrNull { it.id == activeCollectionId }
}

sealed interface UiFeedback {
    data class Message(val text: String, val undoDeleteIds: List<Long> = emptyList()) : UiFeedback
}

class MemoViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val repo = container.memoryRepository
    private val settingsRepo = container.settingsRepository
    private val modelManager = container.modelManager
    private val inference = container.localInferenceEngine
    private val updateManager = container.updateManager

    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val activeMemoryId = MutableStateFlow<Long?>(null)
    private val activeCollectionId = MutableStateFlow<Long?>(null)
    private val searchFilter = MutableStateFlow(SearchFilter())
    private val searchResults = MutableStateFlow<List<SearchResult>>(emptyList())
    private val isSearching = MutableStateFlow(false)
    private val streamingAnswer = MutableStateFlow(StreamingAnswerState())
    private val storageUsageBytes = MutableStateFlow(0L)

    private val _feedback = MutableSharedFlow<UiFeedback>(extraBufferCapacity = 8)
    val feedback = _feedback.asSharedFlow()

    private var searchJob: Job? = null
    private var inferenceJob: Job? = null

    private val baseDataFlow = combine(
        repo.memoriesFlow,
        repo.favoritesFlow,
        repo.collectionsFlow,
        repo.distinctSourcesFlow,
        repo.processingCountFlow
    ) { memories, favorites, collections, sources, processing ->
        BaseDataTuple(memories, favorites, collections, sources, processing)
    }

    private val selectionAndSearchFlow = combine(
        selectedIds,
        activeMemoryId,
        activeCollectionId,
        searchFilter,
        searchResults,
        isSearching
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        SelectionSearchTuple(
            selectedIds = array[0] as Set<Long>,
            activeMemoryId = array[1] as Long?,
            activeCollectionId = array[2] as Long?,
            searchFilter = array[3] as SearchFilter,
            searchResults = array[4] as List<SearchResult>,
            isSearching = array[5] as Boolean
        )
    }

    private val systemStateFlow = combine(
        settingsRepo.settingsFlow,
        CaptureBridge.serviceConnected,
        repo.observeChat(),
        streamingAnswer,
        modelManager.modelsFlow,
        updateManager.state,
        storageUsageBytes
    ) { array ->
        @Suppress("UNCHECKED_CAST")
        SystemStateTuple(
            settings = array[0] as MemoSettings,
            accessibilityConnected = array[1] as Boolean,
            chatMessages = array[2] as List<ChatMessage>,
            streamingAnswer = array[3] as StreamingAnswerState,
            models = array[4] as List<LocalModelStatus>,
            updateState = array[5] as UpdateUiState,
            storageUsageBytes = array[6] as Long
        )
    }

    val uiState: StateFlow<MemoMainUiState> = combine(
        baseDataFlow,
        selectionAndSearchFlow,
        systemStateFlow
    ) { base, selSearch, sys ->
        MemoMainUiState(
            memories = base.memories,
            favorites = base.favorites,
            collections = base.collections,
            distinctSources = base.sources,
            processingCount = base.processing,
            selectedMemoryIds = selSearch.selectedIds,
            activeMemoryId = selSearch.activeMemoryId,
            activeCollectionId = selSearch.activeCollectionId,
            settings = sys.settings,
            accessibilityConnected = sys.accessibilityConnected,
            searchFilter = selSearch.searchFilter,
            searchResults = selSearch.searchResults,
            isSearching = selSearch.isSearching,
            chatMessages = sys.chatMessages,
            streamingAnswer = sys.streamingAnswer,
            models = sys.models,
            updateState = sys.updateState,
            storageUsageBytes = sys.storageUsageBytes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MemoMainUiState())

    init {
        refreshStorageUsage()
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                modelManager.setActiveModels(s.activeLlmModelId, s.activeEmbeddingModelId)
            }
        }
        viewModelScope.launch {
            CaptureBridge.captureEvents.collect { event ->
                when (event) {
                    is CaptureEvent.Saved -> _feedback.tryEmit(UiFeedback.Message("Captured from ${event.title}"))
                    is CaptureEvent.Duplicate -> _feedback.tryEmit(UiFeedback.Message("Similar memory already saved: ${event.title}"))
                    is CaptureEvent.BlockedProtected -> _feedback.tryEmit(UiFeedback.Message(event.reason))
                    is CaptureEvent.Error -> _feedback.tryEmit(UiFeedback.Message(event.message))
                }
                refreshStorageUsage()
            }
        }
        viewModelScope.launch {
            // Auto-check updates once per 6 hours if enabled
            val settings = uiState.value.settings
            val sixHoursMs = 6L * 3_600_000L
            if (settings.autoCheckUpdates && System.currentTimeMillis() - settings.lastUpdateCheckMs > sixHoursMs) {
                checkForUpdates(silent = true)
            }
        }
    }

    fun refreshStorageUsage() {
        viewModelScope.launch {
            storageUsageBytes.value = repo.calculateStorageUsageBytes()
        }
    }

    fun selectMemory(id: Long?) {
        activeMemoryId.value = id
    }

    fun selectCollection(id: Long?) {
        activeCollectionId.value = id
    }

    fun toggleMemorySelection(id: Long) {
        selectedIds.update { current ->
            if (id in current) current - id else current + id
        }
    }

    fun clearSelection() {
        selectedIds.value = emptySet()
    }

    fun toggleFavorite(memory: MemoryItem) {
        viewModelScope.launch {
            repo.toggleFavorite(memory.id, !memory.isFavorite)
        }
    }

    fun updateMemoryTitleAndSummary(id: Long, title: String, summary: String) {
        viewModelScope.launch {
            repo.updateTitleAndSummary(id, title, summary)
            _feedback.tryEmit(UiFeedback.Message("Memory updated"))
        }
    }

    fun moveMemoriesToCollection(ids: List<Long>, collectionId: Long?) {
        viewModelScope.launch {
            repo.moveMemoriesToCollection(ids, collectionId)
            selectedIds.value = emptySet()
            _feedback.tryEmit(UiFeedback.Message("Moved ${ids.size} ${if (ids.size == 1) "memory" else "memories"}"))
        }
    }

    fun deleteMemoriesWithUndo(ids: List<Long>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repo.softDeleteMemories(ids)
            selectedIds.value = emptySet()
            if (activeMemoryId.value in ids) activeMemoryId.value = null
            _feedback.tryEmit(
                UiFeedback.Message(
                    text = "Moved ${ids.size} ${if (ids.size == 1) "memory" else "memories"} to trash",
                    undoDeleteIds = ids
                )
            )
            refreshStorageUsage()
        }
    }

    fun undoDelete(ids: List<Long>) {
        viewModelScope.launch {
            repo.restoreMemories(ids)
        }
    }

    fun createQuickNote(title: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            val id = repo.saveQuickNote(title, body)
            activeMemoryId.value = id
            _feedback.tryEmit(UiFeedback.Message("Saved quick memory"))
            refreshStorageUsage()
        }
    }

    fun importImages(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val saved = repo.saveSharedContent(text = null, imageUris = uris, sourceAppName = "Gallery Import")
            _feedback.tryEmit(UiFeedback.Message("Imported ${saved.size} ${if (saved.size == 1) "image" else "images"}"))
            refreshStorageUsage()
        }
    }

    fun createCollection(name: String, description: String, accentHex: Long) {
        viewModelScope.launch {
            repo.createCollection(name, description, accentHex)
            _feedback.tryEmit(UiFeedback.Message("Created collection \"$name\""))
        }
    }

    fun renameCollection(id: Long, name: String, description: String) {
        viewModelScope.launch {
            repo.renameCollection(id, name, description)
        }
    }

    fun mergeCollections(sourceId: Long, targetId: Long) {
        viewModelScope.launch {
            repo.mergeCollections(sourceId, targetId)
            if (activeCollectionId.value == sourceId) activeCollectionId.value = targetId
            _feedback.tryEmit(UiFeedback.Message("Collections merged"))
        }
    }

    fun deleteCollection(id: Long) {
        viewModelScope.launch {
            repo.deleteCollection(id)
            if (activeCollectionId.value == id) activeCollectionId.value = null
        }
    }

    fun updateSearchQuery(query: String) {
        updateSearchFilter(searchFilter.value.copy(query = query))
    }

    fun updateSearchFilter(filter: SearchFilter) {
        searchFilter.value = filter
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            isSearching.value = true
            delay(180L)
            val results = repo.searchMemories(filter)
            searchResults.value = results
            isSearching.value = false
        }
    }

    fun relatedMemoriesFor(memory: MemoryItem): List<MemoryItem> {
        return MemoryIntelligenceEngine.findRelatedMemories(memory, uiState.value.memories)
    }

    fun askQuestion(question: String) {
        val clean = question.trim()
        if (clean.isBlank()) return
        inferenceJob?.cancel()
        inferenceJob = viewModelScope.launch {
            repo.appendChatMessage("default", ChatRole.USER, clean, emptyList(), false)
            val activeModel = uiState.value.models.firstOrNull {
                it.isActive && it.state == ModelInstallState.INSTALLED
            }
            val modelLabel = if (activeModel != null && activeModel.localPath != null) {
                val ok = inference.verifyOnnxRuntimeSession(activeModel.localPath)
                if (ok) activeModel.spec.name else null
            } else {
                null
            }

            val allMemories = uiState.value.memories
            val ftsIds = repo.getFtsMatchedIds(clean)

            var finalText = ""
            var finalRefs = emptyList<Long>()
            var retrievalOnly = modelLabel == null

            inference.answerQuestion(clean, allMemories, ftsIds, modelLabel).collect { chunk ->
                streamingAnswer.value = StreamingAnswerState(
                    isGenerating = !chunk.isComplete,
                    partialText = chunk.partialText,
                    referencedMemories = chunk.referencedMemories,
                    isGroundedRetrievalOnly = chunk.isGroundedRetrievalOnly
                )
                finalText = chunk.partialText
                finalRefs = chunk.referencedMemories.map { it.id }
                retrievalOnly = chunk.isGroundedRetrievalOnly
            }

            if (finalText.isNotBlank()) {
                repo.appendChatMessage("default", ChatRole.ASSISTANT, finalText, finalRefs, retrievalOnly)
            }
            streamingAnswer.value = StreamingAnswerState()
        }
    }

    fun cancelInference() {
        inferenceJob?.cancel()
        inferenceJob = null
        streamingAnswer.value = StreamingAnswerState()
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            repo.clearChat("default")
        }
    }

    fun updateSettings(transform: (MemoSettings) -> MemoSettings) {
        viewModelScope.launch {
            settingsRepo.update(transform)
        }
    }

    fun startModelDownload(modelId: String) = modelManager.startDownload(modelId)
    fun cancelModelDownload(modelId: String) = modelManager.cancelDownload(modelId)
    fun deleteModel(modelId: String) = modelManager.deleteModel(modelId)

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            val ok = repo.exportBackupJson(uri)
            _feedback.tryEmit(UiFeedback.Message(if (ok) "Backup exported locally" else "Backup export failed"))
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            val count = repo.restoreBackupJson(uri)
            _feedback.tryEmit(UiFeedback.Message("Restored $count ${if (count == 1) "memory" else "memories"}"))
            refreshStorageUsage()
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            repo.clearAllMemoriesAndMedia()
            activeMemoryId.value = null
            selectedIds.value = emptySet()
            _feedback.tryEmit(UiFeedback.Message("All local memories cleared"))
            refreshStorageUsage()
        }
    }

    fun checkForUpdates(silent: Boolean = false) {
        viewModelScope.launch {
            val result = updateManager.checkForUpdate()
            settingsRepo.update { it.copy(lastUpdateCheckMs = System.currentTimeMillis()) }
            if (!silent) {
                when (result) {
                    is UpdateUiState.UpToDate -> _feedback.tryEmit(UiFeedback.Message("You are on the latest version of Memo"))
                    is UpdateUiState.Error -> _feedback.tryEmit(UiFeedback.Message(result.message))
                    else -> Unit
                }
            }
        }
    }

    fun startApkDownload(metadata: ReleaseUpdateMetadata) {
        updateManager.startDownload(metadata, viewModelScope)
    }

    fun cancelApkDownload(metadata: ReleaseUpdateMetadata?) {
        updateManager.cancelDownload(metadata)
    }

    fun dismissUpdateSheet() {
        updateManager.dismiss()
    }

    private data class BaseDataTuple(
        val memories: List<MemoryItem>,
        val favorites: List<MemoryItem>,
        val collections: List<MemoryCollection>,
        val sources: List<SourceAppTuple>,
        val processing: Int
    )

    private data class SelectionSearchTuple(
        val selectedIds: Set<Long>,
        val activeMemoryId: Long?,
        val activeCollectionId: Long?,
        val searchFilter: SearchFilter,
        val searchResults: List<SearchResult>,
        val isSearching: Boolean
    )

    private data class SystemStateTuple(
        val settings: MemoSettings,
        val accessibilityConnected: Boolean,
        val chatMessages: List<ChatMessage>,
        val streamingAnswer: StreamingAnswerState,
        val models: List<LocalModelStatus>,
        val updateState: UpdateUiState,
        val storageUsageBytes: Long
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MemoViewModel(container) as T
        }
    }
}
