package com.keepsake.core.processing.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.keepsake.domain.intelligence.AnalyzeDocument
import com.keepsake.domain.intelligence.ReconcileRecentDocuments
import com.keepsake.domain.processing.ProcessingCoordinator
import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingOutcome
import com.keepsake.domain.search.DocumentIndexer
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/**
 * Runs one processing attempt for one document id. Only the id travels through WorkManager
 * data; the file and its state come from the repository. A finished job is skipped by the
 * coordinator, so a repeated execution is harmless.
 */
@HiltWorker
class DocumentProcessingWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val coordinator: ProcessingCoordinator,
    private val analyzeDocument: AnalyzeDocument,
    private val reconcileRecent: ReconcileRecentDocuments,
    private val index: DocumentIndexer,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val documentId = inputData.getString(ProcessingWork.KEY_DOCUMENT_ID)
            ?: return Result.failure()
        val outcome = try {
            coordinator.process(documentId) { stage ->
                setProgress(
                    workDataOf(
                        ProcessingWork.KEY_STAGE to stage.name,
                        ProcessingWork.KEY_PROGRESS to stage.progress,
                    ),
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ProcessingOutcome.Failed(ProcessingError.Unknown(e.message))
        }
        return when (nextProcessingAttempt(outcome, runAttemptCount)) {
            ProcessingAttempt.SUCCEEDED -> {
                if (analyzeDocument(documentId)) reconcileRecent(documentId)
                index.reindex(documentId)
                Result.success()
            }
            ProcessingAttempt.RETRY -> Result.retry()
            ProcessingAttempt.FAILED -> Result.failure()
        }
    }
}
