package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.model.ProcessingJobStatus
import com.keepsake.core.model.ProcessingJobType
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.FakeProcessingJobRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngestDocumentTest {
    private val documents = FakeDocumentRepository()
    private val storage = FakeDocumentFileStorage()
    private val jobs = FakeProcessingJobRepository()
    private val scheduler = FakeIngestionScheduler()
    private val progress = mutableListOf<ImportProgress>()
    private var ids = 0
    private val ingest = IngestDocument(
        documents = documents,
        storage = storage,
        jobs = jobs,
        scheduler = scheduler,
        now = { 1_000L },
        newId = { "d${++ids}" },
    )

    @Test
    fun `a pdf is copied privately and queued for validation`() = runTest {
        val result = ingest(TestFile("../../grant.pdf", PDF_BYTES)) { progress += it }

        val document = (result as IngestionResult.Imported).document
        assertEquals(DocType.PDF, document.type)
        assertEquals(IngestState.QUEUED, document.state)
        assertEquals("documents/d1/original.pdf", document.storagePath)
        assertEquals(document.contentHash, document.checksum)
        assertTrue(storage.exists(document.storagePath))
        assertEquals(PDF_BYTES.size.toLong(), progress.single().copiedBytes)
        val job = jobs.byId("d1-parse")!!
        assertEquals(ProcessingJobType.PARSE, job.type)
        assertEquals(ProcessingJobStatus.QUEUED, job.status)
        assertEquals(listOf("d1"), scheduler.scheduled)
    }

    @Test
    fun `identical bytes are reported as a duplicate`() = runTest {
        val hash = "hash-${PDF_BYTES.contentHashCode()}"
        documents.seed(
            Document(
                id = "old", contentHash = hash, name = "grant.pdf", title = "Grant",
                type = DocType.PDF, createdAt = 1L,
            ),
        )

        val duplicate = ingest(TestFile("grant-copy.pdf", PDF_BYTES)) as IngestionResult.Duplicate

        assertEquals("old", duplicate.documentId)
        assertEquals("Grant", duplicate.title)
        assertTrue(storage.promoted.isEmpty())
        assertTrue(storage.staging.isEmpty())
        assertEquals(1, documents.list().size)
    }

    @Test
    fun `the same file name with different bytes is imported`() = runTest {
        val other = "%PDF-1.7\nother".toByteArray()
        ingest(TestFile("grant.pdf", other))

        val result = ingest(TestFile("grant.pdf", PDF_BYTES))

        assertTrue(result is IngestionResult.Imported)
        assertEquals(2, documents.list().size)
    }

    @Test
    fun `an unsupported file is rejected before it is copied`() = runTest {
        val result = ingest(TestFile("notes.txt", "hello".toByteArray(), "text/plain"))

        assertTrue((result as IngestionResult.Rejected).error is IngestionError.UnsupportedFormat)
        assertTrue(storage.staging.isEmpty())
        assertTrue(storage.promoted.isEmpty())
        assertTrue(documents.list().isEmpty())
    }

    @Test
    fun `a failed move leaves no file and no record`() = runTest {
        storage.failPromote = true

        val result = ingest(TestFile("grant.pdf", PDF_BYTES))

        assertTrue((result as IngestionResult.Rejected).error is IngestionError.StorageFailure)
        assertTrue(storage.staging.isEmpty())
        assertTrue(storage.promoted.isEmpty())
        assertTrue(documents.list().isEmpty())
    }

    @Test
    fun `a failed insert removes the promoted file`() = runTest {
        documents.failCreate = true

        val result = ingest(TestFile("grant.pdf", PDF_BYTES))

        assertTrue((result as IngestionResult.Rejected).error is IngestionError.DatabaseFailure)
        assertTrue(storage.promoted.isEmpty())
        assertTrue(documents.list().isEmpty())
    }

    @Test
    fun `concurrent imports of the same bytes store one document`() = runTest {
        val results = listOf(
            async(Dispatchers.Default) { ingest(TestFile("a.pdf", PDF_BYTES)) },
            async(Dispatchers.Default) { ingest(TestFile("b.pdf", PDF_BYTES)) },
        ).awaitAll()

        assertEquals(1, results.count { it is IngestionResult.Imported })
        assertEquals(1, results.count { it is IngestionResult.Duplicate })
        assertEquals(1, documents.list().size)
        assertEquals(1, storage.promoted.size)
    }
}
