package com.itznikk.memo.capture

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.itznikk.memo.MemoApplication

class CaptureProcessingWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val memoryId = inputData.getLong(KEY_MEMORY_ID, -1L)
        if (memoryId <= 0L) return Result.failure()

        val app = applicationContext as? MemoApplication ?: return Result.retry()
        return try {
            app.container.memoryRepository.processMemoryOcrAndIntelligence(memoryId)
            Result.success()
        } catch (_: Throwable) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    companion object {
        const val KEY_MEMORY_ID = "memory_id"

        fun enqueue(context: Context, memoryId: Long) {
            val request = OneTimeWorkRequestBuilder<CaptureProcessingWorker>()
                .setInputData(
                    Data.Builder()
                        .putLong(KEY_MEMORY_ID, memoryId)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                "memo_process_$memoryId",
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
