package com.keepsake.feature.ingest.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.keepsake.domain.ingest.IngestionScheduler
import java.util.concurrent.TimeUnit

/** Queues one unique, persisted validation request per document. */
class WorkManagerIngestionScheduler(private val context: Context) : IngestionScheduler {
    override fun schedule(documentId: String) {
        val request = OneTimeWorkRequestBuilder<DocumentValidationWorker>()
            .setInputData(workDataOf(IngestionWork.KEY_DOCUMENT_ID to documentId))
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build())
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                IngestionWork.BACKOFF_SECONDS,
                TimeUnit.SECONDS,
            )
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IngestionWork.uniqueName(documentId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }
}
