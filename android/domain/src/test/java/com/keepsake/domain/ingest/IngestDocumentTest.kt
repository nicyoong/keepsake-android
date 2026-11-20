package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.domain.FakeDocumentRepository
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
    private val progress = mutableListOf<ImportProgress>()
    private var ids = 0
    private val ingest = IngestDocument(
        documents = documents,
        storage = storage,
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
