package com.keepsake.domain.processing

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJob
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.FakeProcessingJobRepository
import com.keepsake.domain.ingest.FakeDocumentFileStorage
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessingCoordinatorTest {
    private val documents = FakeDocumentRepository()
    private val jobs = FakeProcessingJobRepository()
    private val extractions = FakeExtractionRepository()
    private val storage = FakeDocumentFileStorage()
    private val extractor = FakeDocumentTextExtractor()
    private val recorder = ProcessingStateRecorder(documents, jobs, now = { 5_000L })
    private val coordinator = ProcessingCoordinator(
        jobs,
        DocumentExtraction(documents, storage, extractor, now = { 5_000L }),
        ExtractionCommitter(extractions, recorder, now = { 5_000L }),
        recorder,
    )

    private suspend fun seed() {
        documents.seed(
            Document(
                id = "d1", contentHash = "hash", name = "lease.pdf", type = DocType.PDF,
                createdAt = 1L, state = IngestState.READY,
                storagePath = "documents/d1/original.pdf",
            ),
        )
        storage.local["documents/d1/original.pdf"] = File("lease.pdf")
        jobs.seed(
            ProcessingJob(
                id = "d1-extract", documentId = "d1", type = ProcessingJobType.EXTRACT,
                status = ProcessingJobStatus.QUEUED, createdAt = 1L,
            ),
        )
    }

    @Test
    fun `a pdf runs through extraction and chunking into storage`() = runTest {
        seed()
        extractor.pages = listOf(
            PageText(1, "first page", TextSource.EMBEDDED),
            PageText(2, "second page", TextSource.OCR),
        )
        val outcome = coordinator.process("d1")

        assertTrue(outcome is ProcessingOutcome.Completed)
        assertEquals(2, extractions.chunks.size)
        assertEquals(2, extractions.pages.size)
    }

    @Test
    fun `a missing file fails the job and the document`() = runTest {
        seed()
        storage.local.clear()

        val outcome = coordinator.process("d1")

        assertEquals(
            ProcessingOutcome.Failed(ProcessingError.MissingSource("documents/d1/original.pdf")),
            outcome,
        )
        assertEquals("SOURCE_MISSING", jobs.byId("d1-extract")?.errorCategory)
        assertEquals(IngestState.FAILED, documents.byId("d1")?.state)
    }

    @Test
    fun `an extractor failure keeps its category and stored output`() = runTest {
        seed()
        extractor.failure = ProcessingError.CorruptDocument("bad xref")

        val outcome = coordinator.process("d1")

        assertTrue((outcome as ProcessingOutcome.Failed).error is ProcessingError.CorruptDocument)
        assertEquals("CORRUPT_DOCUMENT", jobs.byId("d1-extract")?.errorCategory)
        assertEquals(0, extractions.replaceCalls)
    }

    @Test
    fun `a storage failure is retried because it is recoverable`() = runTest {
        seed()
        extractions.failReplace = true

        val outcome = coordinator.process("d1")

        assertTrue((outcome as ProcessingOutcome.Failed).error is ProcessingError.DatabaseFailure)
        assertEquals(true, jobs.byId("d1-extract")?.recoverable)
        assertEquals(1, jobs.byId("d1-extract")?.attemptCount)
    }

    @Test
    fun `cancellation records a cancelled job and leaves the document ready`() = runTest {
        seed()
        extractor.cancel = true

        val run = runCatching { coordinator.process("d1") }

        assertTrue(run.isFailure)
        assertEquals("CANCELLED", jobs.byId("d1-extract")?.stage)
        assertEquals(IngestState.READY, documents.byId("d1")?.state)
    }
}
