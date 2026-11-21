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
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtractionCommitterTest {
    private val documents = FakeDocumentRepository()
    private val jobs = FakeProcessingJobRepository()
    private val extractions = FakeExtractionRepository()
    private val committer = ExtractionCommitter(
        extractions,
        ProcessingStateRecorder(documents, jobs, now = { 5_000L }),
        now = { 5_000L },
    )
    private val job = ProcessingJob(
        id = "d1-extract", documentId = "d1", type = ProcessingJobType.EXTRACT,
        status = ProcessingJobStatus.RUNNING,
    )

    private suspend fun seed() {
        documents.seed(Document("d1", "hash", "lease.pdf", DocType.PDF, 1L, state = IngestState.PARSING))
        jobs.seed(job)
    }

    @Test
    fun `extracted pages are stored with their chunks`() = runTest {
        seed()
        val pages = ExtractedDocument(
            listOf(
                PageText(1, "first page", TextSource.EMBEDDED),
                PageText(2, "second page", TextSource.OCR),
            ),
        )

        val outcome = committer.commit(job, "d1", pages, 1_200L)

        assertTrue(outcome is ProcessingOutcome.Completed)
        assertEquals(2, extractions.pages.size)
        assertEquals(2, extractions.chunks.size)
        assertEquals(1, (outcome as ProcessingOutcome.Completed).result.ocrPageCount)
        assertEquals(1_200L, outcome.result.durationMillis)
        assertEquals(IngestState.EXTRACTED, documents.byId("d1")?.state)
        assertEquals("COMPLETED", jobs.byId("d1-extract")?.stage)
    }

    @Test
    fun `a document without text is stored for review`() = runTest {
        seed()

        val outcome = committer.commit(job, "d1", ExtractedDocument.Empty, 10L)

        assertTrue(outcome is ProcessingOutcome.NeedsReview)
        assertEquals(0, extractions.chunks.size)
        assertEquals("NEEDS_REVIEW", jobs.byId("d1-extract")?.stage)
    }

    @Test
    fun `output cut at the chunk limit is stored for review`() = runTest {
        seed()
        val limited = ExtractionCommitter(
            extractions,
            ProcessingStateRecorder(documents, jobs, now = { 5_000L }),
            ChunkPlanner(TextChunker(ChunkConfig(20, 4, 5)), maxChunks = 1),
            maxChunks = 1,
        )

        val outcome = limited.commit(
            job,
            "d1",
            ExtractedDocument(listOf(PageText(1, "word ".repeat(20), TextSource.EMBEDDED))),
            10L,
        )

        assertTrue(outcome is ProcessingOutcome.NeedsReview)
        assertEquals(1, extractions.chunks.size)
    }
}
