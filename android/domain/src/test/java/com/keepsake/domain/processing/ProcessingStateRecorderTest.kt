package com.keepsake.domain.processing

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ProcessingStateRecorderTest {
    private val documents = FakeDocumentRepository()
    private val jobs = FakeProcessingJobRepository()
    private val recorder = ProcessingStateRecorder(documents, jobs, now = { 5_000L })
    private val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)
    private val job = ProcessingJob(
        id = "d1-extract", documentId = "d1", type = ProcessingJobType.EXTRACT,
        status = ProcessingJobStatus.QUEUED,
    )

    @Test
    fun `a running stage marks the document as parsing`() = runTest {
        documents.seed(document)
        jobs.seed(job)

        recorder.running(job, document, ProcessingStage.RUNNING_OCR)

        assertEquals(IngestState.PARSING, documents.byId("d1")?.state)
        assertEquals(ProcessingJobStatus.RUNNING, jobs.byId("d1-extract")?.status)
        assertEquals("RUNNING_OCR", jobs.byId("d1-extract")?.stage)
        assertEquals(5_000L, jobs.byId("d1-extract")?.startedAt)
    }

    @Test
    fun `a completed run extracts the document`() = runTest {
        documents.seed(document)
        jobs.seed(job)

        recorder.completed(job, "d1", ProcessingStage.COMPLETED)

        assertEquals(IngestState.EXTRACTED, documents.byId("d1")?.state)
                assertEquals(ProcessingJobStatus.SUCCEEDED, jobs.byId("d1-extract")?.status)
        assertEquals(5_000L, jobs.byId("d1-extract")?.completedAt)
    }

    @Test
    fun `a failure is recorded on both records with its category`() = runTest {
        documents.seed(document)
        jobs.seed(job)

        recorder.failed(job, ProcessingError.CorruptDocument("bad xref"))

        assertEquals(IngestState.FAILED, documents.byId("d1")?.state)
        val stored = jobs.byId("d1-extract")!!
        assertEquals(ProcessingJobStatus.FAILED, stored.status)
        assertEquals("CORRUPT_DOCUMENT", stored.errorCategory)
        assertEquals(1, stored.attemptCount)
        assertEquals(false, stored.recoverable)
    }

    @Test
    fun `a cancelled run leaves the document ready to try again`() = runTest {
        documents.seed(document)
        jobs.seed(job)

        recorder.cancelled(job)

        assertEquals(IngestState.READY, documents.byId("d1")?.state)
        assertEquals(ProcessingJobStatus.CANCELLED, jobs.byId("d1-extract")?.status)
    }
}
