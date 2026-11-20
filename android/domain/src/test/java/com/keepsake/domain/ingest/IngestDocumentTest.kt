package com.keepsake.domain.ingest

import com.keepsake.core.model.DocType
import com.keepsake.core.model.IngestState
import com.keepsake.domain.FakeDocumentRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngestDocumentTest {
    private val documents = FakeDocumentRepository()
    private val storage = FakeDocumentFileStorage()
    private val progress = mutableListOf<ImportProgress>()
    private val ingest = IngestDocument(
        documents = documents,
        storage = storage,
        now = { 1_000L },
        newId = { "d1" },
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
}
