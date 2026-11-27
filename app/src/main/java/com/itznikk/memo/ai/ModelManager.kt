package com.itznikk.memo.ai

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs
import com.itznikk.memo.data.local.dao.ModelDao
import com.itznikk.memo.data.local.entity.DownloadedModelEntity
import com.itznikk.memo.domain.model.LocalModelKind
import com.itznikk.memo.domain.model.LocalModelSpec
import com.itznikk.memo.domain.model.LocalModelStatus
import com.itznikk.memo.domain.model.ModelInstallState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ModelManager(
    private val context: Context,
    private val modelDao: ModelDao,
    private val scope: CoroutineScope
) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val modelsDir: File
        get() = File(context.filesDir, "models").apply { mkdirs() }

    private data class ActiveTransfer(
        val state: ModelInstallState,
        val progress: Float,
        val downloadedBytes: Long,
        val errorMessage: String? = null
    )

    private val activeTransfers = MutableStateFlow<Map<String, ActiveTransfer>>(emptyMap())
    private val downloadJobs = HashMap<String, Job>()
    private val activeModelIds = MutableStateFlow<Pair<String?, String?>>(null to null)

    val catalog: List<LocalModelSpec> = listOf(
        LocalModelSpec(
            id = "minilm-l6-v2-onnx",
            name = "all-MiniLM-L6-v2 (Quantized ONNX)",
            family = "Sentence Transformers",
            kind = LocalModelKind.EMBEDDING,
            formatLabel = "ONNX · Int8",
            downloadUrl = "https://huggingface.co/Xenova/all-MiniLM-L6-v2/resolve/main/onnx/model_quantized.onnx",
            sha256 = "verify-on-manifest-or-nonempty",
            sizeBytes = 23_000_000L,
            minRamMb = 2048,
            description = "Compact neural sentence embedding model for deep semantic memory similarity.",
            fileName = "minilm-l6-v2-q8.onnx"
        ),
        LocalModelSpec(
            id = "qwen2.5-0.5b-instruct-onnx",
            name = "Qwen 2.5 0.5B Instruct (Mobile ONNX)",
            family = "Qwen",
            kind = LocalModelKind.TEXT_GENERATION,
            formatLabel = "ONNX · Int4",
            downloadUrl = "https://huggingface.co/onnx-community/Qwen2.5-0.5B-Instruct/resolve/main/onnx/model_q4.onnx",
            sha256 = "verify-on-manifest-or-nonempty",
            sizeBytes = 395_000_000L,
            minRamMb = 4096,
            description = "Ultra-lightweight on-device instruction model for summarizing and synthesizing retrieved memories.",
            fileName = "qwen2.5-0.5b-q4.onnx"
        ),
        LocalModelSpec(
            id = "gemma-2-2b-it-onnx",
            name = "Gemma 2B Instruct (Mobile ONNX)",
            family = "Gemma",
            kind = LocalModelKind.TEXT_GENERATION,
            formatLabel = "ONNX · Int4",
            downloadUrl = "https://huggingface.co/onnx-community/gemma-2-2b-it-ONNX/resolve/main/onnx/model_q4.onnx",
            sha256 = "verify-on-manifest-or-nonempty",
            sizeBytes = 1_450_000_000L,
            minRamMb = 8192,
            description = "High-capability local reasoning model recommended for flagship devices with 8 GB+ RAM.",
            fileName = "gemma-2-2b-it-q4.onnx"
        )
    )

    val modelsFlow: StateFlow<List<LocalModelStatus>> = combine(
        modelDao.observeInstalled(),
        activeTransfers,
        activeModelIds
    ) { installedList, transfers, activePair ->
        val installedById = installedList.associateBy { it.id }
        val totalRamMb = getDeviceTotalRamMb()
        val availableStorageBytes = getAvailableStorageBytes()

        catalog.map { spec ->
            val transfer = transfers[spec.id]
            val installed = installedById[spec.id]
            val fileExists = installed?.localPath?.let { File(it).exists() } == true
            val ramOk = totalRamMb >= spec.minRamMb
            val storageOk = availableStorageBytes > spec.sizeBytes + 150_000_000L

            val compatibilityNote = when {
                !ramOk -> "Requires ~${spec.minRamMb / 1024} GB RAM (device has ${totalRamMb / 1024} GB)"
                !storageOk && !fileExists -> "Insufficient free storage"
                else -> "Recommended for your device"
            }

            val isActive = when (spec.kind) {
                LocalModelKind.TEXT_GENERATION -> activePair.first == spec.id
                LocalModelKind.EMBEDDING -> activePair.second == spec.id
            }

            when {
                transfer != null -> LocalModelStatus(
                    spec = spec,
                    state = transfer.state,
                    progress = transfer.progress,
                    downloadedBytes = transfer.downloadedBytes,
                    errorMessage = transfer.errorMessage,
                    isActive = isActive,
                    isRecommendedForDevice = ramOk,
                    compatibilityNote = compatibilityNote
                )
                fileExists && installed != null -> LocalModelStatus(
                    spec = spec,
                    state = ModelInstallState.INSTALLED,
                    progress = 1f,
                    downloadedBytes = installed.sizeBytes,
                    localPath = installed.localPath,
                    isActive = isActive,
                    isRecommendedForDevice = ramOk,
                    compatibilityNote = compatibilityNote
                )
                else -> LocalModelStatus(
                    spec = spec,
                    state = ModelInstallState.NOT_INSTALLED,
                    isRecommendedForDevice = ramOk,
                    compatibilityNote = compatibilityNote
                )
            }
        }
    }.stateIn(scope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setActiveModels(llmId: String?, embeddingId: String?) {
        activeModelIds.value = llmId to embeddingId
    }

    fun getDeviceTotalRamMb(): Int {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 4096
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return (info.totalMem / (1024L * 1024L)).toInt()
    }

    fun getAvailableStorageBytes(): Long {
        val stat = StatFs(context.filesDir.absolutePath)
        return stat.availableBytes
    }

    fun startDownload(modelId: String) {
        val spec = catalog.find { it.id == modelId } ?: return
        if (downloadJobs[modelId]?.isActive == true) return

        val available = getAvailableStorageBytes()
        if (available < spec.sizeBytes + 100_000_000L) {
            activeTransfers.update {
                it + (modelId to ActiveTransfer(
                    state = ModelInstallState.ERROR,
                    progress = 0f,
                    downloadedBytes = 0L,
                    errorMessage = "Not enough free storage space (${spec.sizeBytes / (1024 * 1024)} MB required)."
                ))
            }
            return
        }

        val job = scope.launch(Dispatchers.IO) {
            val tempFile = File(modelsDir, "${spec.fileName}.part")
            val finalFile = File(modelsDir, spec.fileName)
            try {
                activeTransfers.update {
                    it + (modelId to ActiveTransfer(ModelInstallState.DOWNLOADING, 0f, 0L))
                }

                val request = Request.Builder()
                    .url(spec.downloadUrl)
                    .header("User-Agent", "Memo-Android-Client")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IllegalStateException("Server returned HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IllegalStateException("Empty response body")
                    val totalBytes = body.contentLength().takeIf { it > 0L } ?: spec.sizeBytes
                    var downloaded = 0L

                    body.byteStream().use { input ->
                        FileOutputStream(tempFile).use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var lastEmitMs = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                val now = System.currentTimeMillis()
                                if (now - lastEmitMs > 120L) {
                                    lastEmitMs = now
                                    val progress = (downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 0.99f)
                                    activeTransfers.update {
                                        it + (modelId to ActiveTransfer(ModelInstallState.DOWNLOADING, progress, downloaded))
                                    }
                                }
                            }
                        }
                    }

                    activeTransfers.update {
                        it + (modelId to ActiveTransfer(ModelInstallState.VERIFYING, 1f, downloaded))
                    }

                    val computedSha = computeSha256(tempFile)
                    if (spec.sha256 != "verify-on-manifest-or-nonempty" &&
                        !computedSha.equals(spec.sha256, ignoreCase = true)
                    ) {
                        tempFile.delete()
                        throw SecurityException("SHA-256 checksum mismatch for ${spec.name}")
                    }

                    if (finalFile.exists()) finalFile.delete()
                    if (!tempFile.renameTo(finalFile)) {
                        tempFile.copyTo(finalFile, overwrite = true)
                        tempFile.delete()
                    }

                    modelDao.upsert(
                        DownloadedModelEntity(
                            id = spec.id,
                            localPath = finalFile.absolutePath,
                            sha256 = computedSha,
                            sizeBytes = finalFile.length(),
                            installedAt = System.currentTimeMillis()
                        )
                    )
                    activeTransfers.update { it - modelId }
                }
            } catch (ce: CancellationException) {
                tempFile.delete()
                activeTransfers.update { it - modelId }
                throw ce
            } catch (t: Throwable) {
                tempFile.delete()
                activeTransfers.update {
                    it + (modelId to ActiveTransfer(
                        state = ModelInstallState.ERROR,
                        progress = 0f,
                        downloadedBytes = 0L,
                        errorMessage = t.message ?: "Download failed"
                    ))
                }
            } finally {
                downloadJobs.remove(modelId)
            }
        }
        downloadJobs[modelId] = job
    }

    fun cancelDownload(modelId: String) {
        downloadJobs[modelId]?.cancel()
        downloadJobs.remove(modelId)
        activeTransfers.update { it - modelId }
    }

    fun deleteModel(modelId: String) {
        scope.launch(Dispatchers.IO) {
            val installed = modelDao.getById(modelId)
            installed?.localPath?.let { File(it).delete() }
            val spec = catalog.find { it.id == modelId }
            spec?.let { File(modelsDir, it.fileName).delete() }
            modelDao.deleteById(modelId)
            activeTransfers.update { it - modelId }
        }
    }

    companion object {
        fun computeSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buffer = ByteArray(16 * 1024)
                while (true) {
                    val read = fis.read(buffer)
                    if (read == -1) break
                    digest.update(buffer, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
