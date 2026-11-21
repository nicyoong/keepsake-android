package com.keepsake.core.processing.work

import com.keepsake.domain.processing.ProcessingError
import com.keepsake.domain.processing.ProcessingOutcome
import com.keepsake.domain.processing.ProcessingResult
import org.junit.Assert.assertEquals
import org.junit.Test

class ProcessingWorkTest {
    private val result = ProcessingResult(2, 3, 1, 100L)

    @Test
    fun `each document gets one unique work name`() {
        assertEquals("process-d1", ProcessingWork.uniqueName("d1"))
        assertEquals(3, ProcessingWork.MAX_ATTEMPTS)
        assertEquals("documentId", ProcessingWork.KEY_DOCUMENT_ID)
    }

    @Test
    fun `completed and review outcomes succeed`() {
        assertEquals(
            ProcessingAttempt.SUCCEEDED,
            nextProcessingAttempt(ProcessingOutcome.Completed(result), 0),
        )
        assertEquals(
            ProcessingAttempt.SUCCEEDED,
            nextProcessingAttempt(ProcessingOutcome.NeedsReview(result), 0),
        )
        assertEquals(
            ProcessingAttempt.SUCCEEDED,
            nextProcessingAttempt(ProcessingOutcome.Skipped, 0),
        )
    }

    @Test
    fun `a recoverable failure retries until the attempt limit`() {
        val failure = ProcessingOutcome.Failed(ProcessingError.StorageFailure("disk"))

        assertEquals(ProcessingAttempt.RETRY, nextProcessingAttempt(failure, 0))
        assertEquals(ProcessingAttempt.RETRY, nextProcessingAttempt(failure, 1))
        assertEquals(ProcessingAttempt.FAILED, nextProcessingAttempt(failure, 2))
    }

    @Test
    fun `a terminal failure is not retried`() {
        val failure = ProcessingOutcome.Failed(ProcessingError.CorruptDocument("bad"))
        assertEquals(ProcessingAttempt.FAILED, nextProcessingAttempt(failure, 0))
        assertEquals(ProcessingAttempt.FAILED, nextProcessingAttempt(ProcessingOutcome.Cancelled, 0))
    }
}
