package com.keepsake.feature.ingest.work

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.keepsake.domain.ingest.ValidateIngestedDocument
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CancellationException

/** Validates the private copy of one document once, retrying with backoff on errors. */
@HiltWorker
class DocumentValidationWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val validate: ValidateIngestedDocument,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val documentId = inputData.getString(IngestionWork.KEY_DOCUMENT_ID)
            ?: return Result.failure()
        val valid = try {
            validate(documentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }
        return when (nextAttempt(valid, runAttemptCount)) {
            IngestionAttempt.SUCCEEDED -> Result.success()
            IngestionAttempt.RETRY -> Result.retry()
            IngestionAttempt.FAILED -> Result.failure()
        }
    }
}
