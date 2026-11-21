package com.keepsake.core.processing.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.keepsake.domain.processing.ProcessingScheduler
import java.util.concurrent.TimeUnit

/** Queues one unique, persisted processing request per document. */
class WorkManagerProcessingScheduler(private val context: Context) : ProcessingScheduler {
    override fun schedule(documentId: String) {
        val request = OneTimeWorkRequestBuilder<DocumentProcessingWorker>()
            .setInputData(workDataOf(ProcessingWork.KEY_DOCUMENT_ID to documentId))
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                ProcessingWork.BACKOFF_SECONDS,
                TimeUnit.SECONDS,
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            ProcessingWork.uniqueName(documentId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
