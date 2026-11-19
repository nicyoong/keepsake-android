package com.keepsake.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingJobTest {

    private val job = ProcessingJob(
        id = "j1",
        documentId = "d1",
        type = ProcessingJobType.PARSE,
        status = ProcessingJobStatus.QUEUED,
    )

    @Test
    fun `a new job starts without attempts or errors`() {
        assertEquals(0, job.attemptCount)
        assertEquals(3, job.maxAttempts)
        assertNull(job.lastError)
    }

    @Test
    fun `finished job states are terminal`() {
        assertTrue(
            ProcessingJobStatus.entries.filter { it.isTerminal } ==
                listOf(ProcessingJobStatus.SUCCEEDED, ProcessingJobStatus.FAILED, ProcessingJobStatus.CANCELLED),
        )
    }
}
