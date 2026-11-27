package com.itznikk.memo

import android.app.Application
import android.content.Context
import com.itznikk.memo.ai.HybridSearchEngine
import com.itznikk.memo.ai.LocalInferenceEngine
import com.itznikk.memo.ai.MemoryIntelligenceEngine
import com.itznikk.memo.ai.ModelManager
import com.itznikk.memo.ai.OcrEngine
import com.itznikk.memo.data.local.MemoDatabase
import com.itznikk.memo.data.preferences.SettingsRepository
import com.itznikk.memo.data.repository.MemoryRepository
import com.itznikk.memo.update.GitHubUpdateManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val database: MemoDatabase = MemoDatabase.create(context, applicationScope)
    val settingsRepository = SettingsRepository(context)
    val ocrEngine = OcrEngine()
    val searchEngine = HybridSearchEngine(MemoryIntelligenceEngine)
    val memoryRepository = MemoryRepository(
        context = context,
        database = database,
        ocrEngine = ocrEngine,
        intelligence = MemoryIntelligenceEngine,
        searchEngine = searchEngine
    )
    val modelManager = ModelManager(
        context = context,
        modelDao = database.modelDao(),
        scope = applicationScope
    )
    val localInferenceEngine = LocalInferenceEngine(searchEngine)
    val updateManager = GitHubUpdateManager(context)
}

class MemoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
