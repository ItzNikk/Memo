package com.itznikk.memo.capture

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.itznikk.memo.MemoApplication
import kotlinx.coroutines.launch

class ShareReceiverActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MemoApplication
        val action = intent?.action
        val sharedText = intent?.getStringExtra(Intent.EXTRA_TEXT)
        val subject = intent?.getStringExtra(Intent.EXTRA_SUBJECT)
        val combinedText = listOfNotNull(subject, sharedText).filter { it.isNotBlank() }.joinToString("\n")

        val imageUris = buildList {
            when (action) {
                Intent.ACTION_SEND -> {
                    getParcelableUri(Intent.EXTRA_STREAM)?.let { add(it) }
                }
                Intent.ACTION_SEND_MULTIPLE -> {
                    getParcelableUriList(Intent.EXTRA_STREAM).let { addAll(it) }
                }
            }
        }

        lifecycleScope.launch {
            val savedIds = app.container.memoryRepository.saveSharedContent(
                text = combinedText.ifBlank { null },
                imageUris = imageUris,
                sourceAppName = "Shared to Memo"
            )
            val message = if (savedIds.isNotEmpty()) {
                "Saved ${savedIds.size} ${if (savedIds.size == 1) "memory" else "memories"} to Mind Space"
            } else {
                "Nothing shareable found"
            }
            Toast.makeText(applicationContext, message, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUri(key: String): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableExtra(key, Uri::class.java)
        } else {
            intent?.getParcelableExtra(key)
        }
    }

    @Suppress("DEPRECATION")
    private fun getParcelableUriList(key: String): List<Uri> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent?.getParcelableArrayListExtra(key, Uri::class.java).orEmpty()
        } else {
            intent?.getParcelableArrayListExtra<Uri>(key).orEmpty()
        }
    }
}
