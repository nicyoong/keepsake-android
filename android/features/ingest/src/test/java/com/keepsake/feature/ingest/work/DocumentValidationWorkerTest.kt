package com.keepsake.feature.ingest.work

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.keepsake.domain.ingest.ValidateIngestedDocument
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DocumentValidationWorkerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun params(attempt: Int = 0, documentId: String? = "d1"): WorkerParameters {
        val params = mockk<WorkerParameters>(relaxed = true)
        every { params.runAttemptCount } returns attempt
        every { params.inputData } returns workDataOf(
            *listOfNotNull(documentId?.let { IngestionWork.KEY_DOCUMENT_ID to it }).toTypedArray(),
        )
        return params
    }

    @Test
    fun `a missing document id fails`() = runTest {
        val worker = DocumentValidationWorker(context, params(documentId = null), mockk(relaxed = true))
        assertEquals(androidx.work.ListenableWorker.Result.failure(), worker.doWork())
    }

    @Test
    fun `a valid document succeeds`() = runTest {
        val validate = mockk<ValidateIngestedDocument>()
        coEvery { validate("d1") } returns true
        val worker = DocumentValidationWorker(context, params(), validate)
        assertEquals(androidx.work.ListenableWorker.Result.success(), worker.doWork())
    }

    @Test
    fun `an invalid document retries then fails`() = runTest {
        val validate = mockk<ValidateIngestedDocument>()
        coEvery { validate("d1") } returns false
        assertEquals(
            androidx.work.ListenableWorker.Result.retry(),
            DocumentValidationWorker(context, params(attempt = 0), validate).doWork(),
        )
        assertEquals(
            androidx.work.ListenableWorker.Result.failure(),
            DocumentValidationWorker(context, params(attempt = 2), validate).doWork(),
        )
    }

    @Test
    fun `a validation error retries`() = runTest {
        val validate = mockk<ValidateIngestedDocument>()
        coEvery { validate("d1") } throws IllegalStateException("disk")
        val worker = DocumentValidationWorker(context, params(), validate)
        assertEquals(androidx.work.ListenableWorker.Result.retry(), worker.doWork())
    }
}
