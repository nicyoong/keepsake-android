package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RetryProcessingTest {
    private val jobs = FakeProcessingJobRepository()
    private val scheduler = FakeProcessingScheduler()
    private val retry = RetryProcessing(jobs, scheduler, now = { 5_000L })

    @Test
    fun `a failed job is queued again and scheduled`() = runTest {
        jobs.seed(job(ProcessingJobStatus.FAILED, attempts = 2))

        assertTrue(retry("d1"))

        assertEquals(ProcessingJobStatus.QUEUED, jobs.byId("d1-extract")?.status)
        assertEquals(0, jobs.byId("d1-extract")?.attemptCount)
        assertEquals(listOf("d1"), scheduler.scheduled)
    }

    @Test
    fun `a running job is left alone`() = runTest {
        jobs.seed(job(ProcessingJobStatus.RUNNING, attempts = 1))

        assertFalse(retry("d1"))
        assertTrue(scheduler.scheduled.isEmpty())
    }

    @Test
    fun `a document without a job is not retried`() = runTest {
        assertFalse(retry("d1"))
    }

    private fun job(status: ProcessingJobStatus, attempts: Int) = ProcessingJob(
        id = "d1-extract",
        documentId = "d1",
        type = ProcessingJobType.EXTRACT,
        status = status,
        attemptCount = attempts,
        lastError = "earlier failure",
    )
}
