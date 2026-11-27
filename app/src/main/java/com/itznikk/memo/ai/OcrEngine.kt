package com.itznikk.memo.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.coroutines.resume

class OcrEngine {

    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun extractTextFromFile(imagePath: String): String = withContext(Dispatchers.IO) {
        val file = File(imagePath)
        if (!file.exists()) return@withContext ""
        val bitmap = decodeBoundedBitmap(file.absolutePath, maxDimension = 2048) ?: return@withContext ""
        try {
            extractTextFromBitmap(bitmap)
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun extractTextFromBitmap(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        val image = InputImage.fromBitmap(bitmap, 0)
        suspendCancellableCoroutine { continuation ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    if (continuation.isActive) {
                        val cleaned = result.textBlocks
                            .joinToString("\n") { block -> block.text.trim() }
                            .trim()
                        continuation.resume(cleaned)
                    }
                }
                .addOnFailureListener {
                    if (continuation.isActive) {
                        continuation.resume("")
                    }
                }
        }
    }

    fun mergeOcrAndAccessibilityText(ocrText: String, accessibilityText: String): String {
        val seen = LinkedHashSet<String>()
        val result = ArrayList<String>()
        fun addLines(source: String) {
            source.lineSequence()
                .map { it.trim().replace(Regex("\\s+"), " ") }
                .filter { it.length >= 2 }
                .forEach { line ->
                    val normalized = line.lowercase()
                    if (seen.add(normalized)) {
                        result.add(line)
                    }
                }
        }
        addLines(accessibilityText)
        addLines(ocrText)
        return result.joinToString("\n")
    }

    companion object {
        fun decodeBoundedBitmap(path: String, maxDimension: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val largest = maxOf(bounds.outWidth, bounds.outHeight)
            while (largest / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            return BitmapFactory.decodeFile(path, opts)
        }
    }
}
