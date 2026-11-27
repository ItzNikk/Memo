package com.itznikk.memo.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.core.content.FileProvider
import com.itznikk.memo.BuildConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

@Immutable
@Serializable
data class ReleaseUpdateMetadata(
    val versionCode: Int,
    val versionName: String,
    val apkDownloadUrl: String,
    val apkSizeBytes: Long,
    val sha256: String,
    val minSdk: Int = 26,
    val supportedAbis: List<String> = listOf("universal"),
    val releaseNotes: String = "",
    val commitSha: String = "",
    val publishedAt: String = ""
)

@Serializable
private data class GitHubReleaseResponse(
    val tag_name: String = "",
    val name: String = "",
    val body: String = "",
    val published_at: String = "",
    val assets: List<GitHubAsset> = emptyList()
)

@Serializable
private data class GitHubAsset(
    val name: String = "",
    val size: Long = 0L,
    val browser_download_url: String = ""
)

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class UpdateAvailable(val metadata: ReleaseUpdateMetadata) : UpdateUiState
    data class Downloading(val metadata: ReleaseUpdateMetadata, val progress: Float, val downloadedBytes: Long) : UpdateUiState
    data class Verifying(val metadata: ReleaseUpdateMetadata) : UpdateUiState
    data class ReadyToInstall(val metadata: ReleaseUpdateMetadata, val apkFile: File) : UpdateUiState
    data class Error(val message: String, val metadata: ReleaseUpdateMetadata? = null) : UpdateUiState
}

class GitHubUpdateManager(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val state = _state.asStateFlow()

    private var downloadJob: Job? = null

    private val updatesDir: File
        get() = File(context.cacheDir, "updates").apply { mkdirs() }

    suspend fun checkForUpdate(currentVersionCode: Int = BuildConfig.VERSION_CODE): UpdateUiState =
        withContext(Dispatchers.IO) {
            _state.value = UpdateUiState.Checking
            try {
                val url = "https://api.github.com/repos/${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}/releases/latest"
                val request = Request.Builder()
                    .url(url)
                    .header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Memo-Android/${BuildConfig.VERSION_NAME}")
                    .build()

                client.newCall(request).execute().use { response ->
                    if (response.code == 404) {
                        return@withContext UpdateUiState.UpToDate.also { _state.value = it }
                    }
                    if (response.code == 403 || response.code == 429) {
                        val msg = "GitHub API rate limit reached. Try again later."
                        return@withContext UpdateUiState.Error(msg).also { _state.value = it }
                    }
                    if (!response.isSuccessful) {
                        val msg = "Update check failed (HTTP ${response.code})."
                        return@withContext UpdateUiState.Error(msg).also { _state.value = it }
                    }

                    val body = response.body?.string().orEmpty()
                    val release = json.decodeFromString<GitHubReleaseResponse>(body)
                    val metadataAsset = release.assets.firstOrNull { it.name == "update-metadata.json" }

                    val metadata = if (metadataAsset != null) {
                        fetchMetadataAsset(metadataAsset.browser_download_url)
                    } else {
                        fallbackMetadataFromRelease(release)
                    }

                    val result = when {
                        metadata == null -> UpdateUiState.UpToDate
                        !isCompatibleWithDevice(metadata) -> UpdateUiState.UpToDate
                        metadata.versionCode > currentVersionCode -> UpdateUiState.UpdateAvailable(metadata)
                        else -> UpdateUiState.UpToDate
                    }
                    _state.value = result
                    result
                }
            } catch (t: Throwable) {
                val err = UpdateUiState.Error(t.message ?: "Unable to reach GitHub Releases.")
                _state.value = err
                err
            }
        }

    fun startDownload(metadata: ReleaseUpdateMetadata, scope: kotlinx.coroutines.CoroutineScope) {
        if (downloadJob?.isActive == true) return
        downloadJob = scope.launch {
            downloadAndVerifyApk(metadata)
        }
    }

    suspend fun downloadAndVerifyApk(metadata: ReleaseUpdateMetadata) = withContext(Dispatchers.IO) {
        val targetFile = File(updatesDir, "memo-v${metadata.versionName}.apk")
        val partFile = File(updatesDir, "memo-v${metadata.versionName}.apk.part")

        if (updatesDir.usableSpace < metadata.apkSizeBytes + 40_000_000L) {
            _state.value = UpdateUiState.Error("Insufficient storage to download update APK.", metadata)
            return@withContext
        }

        try {
            _state.value = UpdateUiState.Downloading(metadata, 0f, 0L)
            val req = Request.Builder()
                .url(metadata.apkDownloadUrl)
                .header("User-Agent", "Memo-Android/${BuildConfig.VERSION_NAME}")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("APK download failed (HTTP ${resp.code})")
                }
                val body = resp.body ?: throw IllegalStateException("Empty APK response")
                val total = body.contentLength().takeIf { it > 0L } ?: metadata.apkSizeBytes
                var downloaded = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { out ->
                        val buffer = ByteArray(16 * 1024)
                        var lastEmit = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 100L) {
                                lastEmit = now
                                val p = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 0.99f) else 0f
                                _state.value = UpdateUiState.Downloading(metadata, p, downloaded)
                            }
                        }
                    }
                }
            }

            _state.value = UpdateUiState.Verifying(metadata)

            if (metadata.sha256.isNotBlank()) {
                val actualSha = computeFileSha256(partFile)
                if (!actualSha.equals(metadata.sha256, ignoreCase = true)) {
                    partFile.delete()
                    throw SecurityException("APK SHA-256 verification failed. File may be corrupted.")
                }
            }

            if (!verifyArchivePackageAndSignature(partFile)) {
                partFile.delete()
                throw SecurityException("Downloaded APK package or signing certificate does not match this app.")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            _state.value = UpdateUiState.ReadyToInstall(metadata, targetFile)
        } catch (ce: CancellationException) {
            partFile.delete()
            _state.value = UpdateUiState.UpdateAvailable(metadata)
            throw ce
        } catch (t: Throwable) {
            partFile.delete()
            _state.value = UpdateUiState.Error(t.message ?: "Update download failed", metadata)
        }
    }

    fun cancelDownload(metadata: ReleaseUpdateMetadata? = null) {
        downloadJob?.cancel()
        downloadJob = null
        _state.value = if (metadata != null) UpdateUiState.UpdateAvailable(metadata) else UpdateUiState.Idle
    }

    fun canRequestPackageInstalls(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownSourcesPermissionIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                android.net.Uri.parse("package:${context.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun createInstallApkIntent(apkFile: File): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun dismiss() {
        _state.value = UpdateUiState.Idle
    }

    private fun fetchMetadataAsset(url: String): ReleaseUpdateMetadata? {
        val req = Request.Builder().url(url).header("User-Agent", "Memo-Android").build()
        return client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val body = resp.body?.string() ?: return null
            runCatching { json.decodeFromString<ReleaseUpdateMetadata>(body) }.getOrNull()
        }
    }

    private fun fallbackMetadataFromRelease(release: GitHubReleaseResponse): ReleaseUpdateMetadata? {
        val apkAsset = release.assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) } ?: return null
        val parsedVersionCode = Regex("""v?(\d+)\.(\d+)\.(\d+)""").find(release.tag_name)?.let { match ->
            val major = match.groupValues[1].toIntOrNull() ?: 1
            val minor = match.groupValues[2].toIntOrNull() ?: 0
            val patch = match.groupValues[3].toIntOrNull() ?: 0
            major * 10_000 + minor * 100 + patch
        } ?: return null

        return ReleaseUpdateMetadata(
            versionCode = parsedVersionCode,
            versionName = release.tag_name.removePrefix("v"),
            apkDownloadUrl = apkAsset.browser_download_url,
            apkSizeBytes = apkAsset.size,
            sha256 = "",
            releaseNotes = release.body,
            publishedAt = release.published_at
        )
    }

    fun isCompatibleWithDevice(metadata: ReleaseUpdateMetadata): Boolean {
        if (Build.VERSION.SDK_INT < metadata.minSdk) return false
        if (metadata.supportedAbis.isEmpty() || "universal" in metadata.supportedAbis) return true
        return Build.SUPPORTED_ABIS.any { it in metadata.supportedAbis }
    }

    @Suppress("DEPRECATION")
    private fun verifyArchivePackageAndSignature(apkFile: File): Boolean {
        val pm = context.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            PackageManager.GET_SIGNATURES
        }
        val archiveInfo = pm.getPackageArchiveInfo(apkFile.absolutePath, flags) ?: return false
        val expectedBasePkg = context.packageName.removeSuffix(".debug")
        val archiveBasePkg = archiveInfo.packageName.removeSuffix(".debug")
        if (archiveBasePkg != expectedBasePkg) return false

        // Compare signing certificates if installed app and archive are both signed
        val installedInfo = runCatching { pm.getPackageInfo(context.packageName, flags) }.getOrNull() ?: return true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val installedSigs = installedInfo.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
            val archiveSigs = archiveInfo.signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet().orEmpty()
            if (installedSigs.isNotEmpty() && archiveSigs.isNotEmpty()) {
                return installedSigs.intersect(archiveSigs).isNotEmpty()
            }
        }
        return true
    }

    companion object {
        fun parseMetadataJson(rawJson: String): ReleaseUpdateMetadata? {
            return runCatching {
                Json { ignoreUnknownKeys = true }.decodeFromString<ReleaseUpdateMetadata>(rawJson)
            }.getOrNull()
        }

        fun computeFileSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { fis ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = fis.read(buf)
                    if (read == -1) break
                    digest.update(buf, 0, read)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
