package com.keepsake.domain.processing

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StartProcessingTest {
    private val jobs = FakeProcessingJobRepository()
    private val scheduler = FakeProcessingScheduler()
    private val start = StartProcessing(jobs, scheduler, now = { 5_000L })

    @Test
    fun `the first run creates one queued extraction job and schedules it`() = runTest {
        assertEquals("d1-extract", start("d1"))

        val job = jobs.byId("d1-extract")!!
        assertEquals(ProcessingJobType.EXTRACT, job.type)
        assertEquals(ProcessingJobStatus.QUEUED, job.status)
        assertEquals(5_000L, job.createdAt)
        assertEquals(listOf("d1"), scheduler.scheduled)
    }

    @Test
    fun `a second request reuses the stored job`() = runTest {
        start("d1")
        start("d1")

        assertEquals(1, jobs.observeJobs("d1").first().size)
        assertEquals(listOf("d1", "d1"), scheduler.scheduled)
    }

    @Test
    fun `a finished job is queued again without its old attempts`() = runTest {
        jobs.seed(
            ProcessingJob(
                id = "d1-extract", documentId = "d1", type = ProcessingJobType.EXTRACT,
                status = ProcessingJobStatus.FAILED, attemptCount = 2, lastError = "bad xref",
            ),
        )

        start("d1")

        val job = jobs.byId("d1-extract")!!
        assertEquals(ProcessingJobStatus.QUEUED, job.status)
        assertEquals(0, job.attemptCount)
        assertNull(job.lastError)
    }
}
