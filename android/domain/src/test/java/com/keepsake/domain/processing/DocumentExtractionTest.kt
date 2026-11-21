package com.keepsake.domain.processing

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.FakeDocumentRepository
import com.keepsake.domain.ingest.FakeDocumentFileStorage
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentExtractionTest {
    private val documents = FakeDocumentRepository()
    private val storage = FakeDocumentFileStorage()
    private val extractor = FakeDocumentTextExtractor()
    private val extraction = DocumentExtraction(documents, storage, extractor, now = { 9_000L })

    private fun seed(type: DocType = DocType.PDF, stored: Boolean = true) {
        documents.seed(
            Document(
                id = "d1", contentHash = "hash", name = "file", type = type,
                createdAt = 1L, storagePath = "documents/d1/original",
            ),
        )
        if (stored) storage.local["documents/d1/original"] = File("original")
    }

    @Test
    fun `a stored pdf is extracted with its stages`() = runTest {
        seed()
        val stages = mutableListOf<ProcessingStage>()

        val attempt = extraction.attempt("d1") { stages += it }

        assertTrue(attempt is ExtractionAttempt.Ready)
        attempt as ExtractionAttempt.Ready
        assertEquals("page text", attempt.pages.pages.single().text)
        assertEquals(listOf(ProcessingStage.EXTRACTING_TEXT), stages)
    }

    @Test fun `a missing record or file is unavailable`() = runTest {
        assertEquals(
            ProcessingError.MissingSource("d1"),
            (extraction.attempt("d1") {} as ExtractionAttempt.Unavailable).error,
        )
        seed(stored = false)
        assertEquals(
            ProcessingError.MissingSource("documents/d1/original"),
            (extraction.attempt("d1") {} as ExtractionAttempt.Unavailable).error,
        )
    }
}
