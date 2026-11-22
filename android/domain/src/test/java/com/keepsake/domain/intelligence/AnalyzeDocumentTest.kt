package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import com.keepsake.domain.DocumentRepository
import com.keepsake.domain.processing.ExtractionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyzeDocumentTest {

    private val documents = mockk<DocumentRepository>()
    private val extractions = mockk<ExtractionRepository>()
    private val repository = mockk<IntelligenceRepository>(relaxed = true)

    private fun useCase() = AnalyzeDocument(documents, extractions, repository, now = { 10L })

    private val invoice = """
        INVOICE
        Invoice No: INV-42
        Issue Date: 2026-01-12
        Total: RM 1,100.00
    """.trimIndent()

    @Test
    fun `a document with text is published under the next version`() = runTest {
        coEvery { repository.latestVersion("d1") } returns 2
        coEvery { extractions.chunks("d1") } returns listOf(
            Chunk("d1:c0", "d1", 0, 1, null, invoice, 0, invoice.length, null, 1L),
        )
        coEvery { documents.byId("d1") } returns Document("d1", "h", "invoice.pdf", DocType.PDF, 1L)
        coEvery { repository.publish(any()) } returns true

        assertTrue(useCase().invoke("d1"))

        coVerify {
            repository.publish(
                match { it.extractionVersion == 3 && it.category == DocumentCategory.INVOICE },
            )
        }
    }

    @Test
    fun `an analysis failure is recorded by type and publishes nothing new`() = runTest {
        coEvery { repository.latestVersion("d1") } returns 0
        coEvery { extractions.chunks("d1") } returns listOf(
            Chunk("d1:c0", "d1", 0, 1, null, "x", 0, 1, null, 1L),
        )
        coEvery { documents.byId("d1") } returns null
        coEvery { repository.publish(any()) } throws IllegalStateException("sensitive text")

        assertFalse(useCase().invoke("d1"))

        coVerify { repository.recordFailure("d1", 1, "intelligence-1", "IllegalStateException", 10L) }
    }
}
