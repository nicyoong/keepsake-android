package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ReconcileProcessingTest {
    private val jobs = FakeProcessingJobRepository()
    private val scheduler = FakeProcessingScheduler()
    private val reconcile = ReconcileProcessing(jobs, scheduler)

    @Test
    fun `queued and interrupted extraction jobs are scheduled again`() = runTest {
        jobs.seed(
            job("d1", ProcessingJobStatus.QUEUED, ProcessingJobType.EXTRACT),
            job("d2", ProcessingJobStatus.RUNNING, ProcessingJobType.EXTRACT),
            job("d3", ProcessingJobStatus.SUCCEEDED, ProcessingJobType.EXTRACT),
            job("d4", ProcessingJobStatus.QUEUED, ProcessingJobType.EMBED),
        )

        assertEquals(2, reconcile())

        assertEquals(listOf("d1", "d2"), scheduler.scheduled)
    }

    @Test
    fun `nothing is scheduled when no work is pending`() = runTest {
        jobs.seed(job("d1", ProcessingJobStatus.SUCCEEDED, ProcessingJobType.EXTRACT))

        assertEquals(0, reconcile())
        assertEquals(emptyList<String>(), scheduler.scheduled)
    }

    private fun job(documentId: String, status: ProcessingJobStatus, type: ProcessingJobType) =
        ProcessingJob(
            id = "$documentId-extract",
            documentId = documentId,
            type = type,
            status = status,
        )
}
