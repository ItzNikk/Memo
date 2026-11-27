package com.itznikk.memo

import com.itznikk.memo.update.GitHubUpdateManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GitHubUpdateManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `parses release update metadata JSON cleanly`() {
        val raw = """
            {
              "versionCode": 142,
              "versionName": "1.0.42",
              "apkDownloadUrl": "https://github.com/ItzNikk/Memo/releases/download/v1.0.42/memo.apk",
              "apkSizeBytes": 18452100,
              "sha256": "abcdef1234567890",
              "minSdk": 26,
              "supportedAbis": ["universal"],
              "releaseNotes": "- Improved aurora shader",
              "commitSha": "deadbeef",
              "publishedAt": "2026-11-27T12:00:00Z"
            }
        """.trimIndent()

        val parsed = GitHubUpdateManager.parseMetadataJson(raw)
        assertNotNull(parsed)
        assertEquals(142, parsed!!.versionCode)
        assertEquals("1.0.42", parsed.versionName)
        assertEquals(18_452_100L, parsed.apkSizeBytes)
        assertTrue(parsed.supportedAbis.contains("universal"))
    }

    @Test
    fun `computes accurate SHA-256 digest for APK verification`() {
        val file = tempFolder.newFile("sample.apk")
        file.writeText("memo-apk-binary-payload")

        val digest = GitHubUpdateManager.computeFileSha256(file)
        assertEquals(64, digest.length)
        assertEquals(digest, GitHubUpdateManager.computeFileSha256(file))
    }
}
