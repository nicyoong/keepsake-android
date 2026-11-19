package com.keepsake.domain.usecase

import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingUseCaseTest {

    private val repository = FakeProcessingJobRepository()

    private fun job(id: String, documentId: String, status: ProcessingJobStatus) =
        ProcessingJob(
            id = id,
            documentId = documentId,
            type = ProcessingJobType.PARSE,
            status = status,
        )

    @Test
    fun `only unfinished jobs of the requested document are observed`() = runTest {
        repository.seed(
            job("j1", "d1", ProcessingJobStatus.RUNNING),
            job("j2", "d1", ProcessingJobStatus.FAILED),
            job("j3", "d1", ProcessingJobStatus.SUCCEEDED),
            job("j4", "d2", ProcessingJobStatus.QUEUED),
        )

        assertEquals(listOf("j1"), ObserveProcessingJobs(repository)("d1").first().map { it.id })
        assertTrue(ObserveProcessingJobs(repository)("d3").first().isEmpty())
    }
}
