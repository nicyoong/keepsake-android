package com.keepsake.domain.processing

import com.keepsake.core.model.DocType
import com.keepsake.core.model.Document
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentTextExtractorTest {

    @Test
    fun `an extractor reports stages, progress and pages`() = runTest {
        val stages = mutableListOf<ProcessingStage>()
        var progress = 0 to 0
        val document = Document("d1", "hash", "lease.pdf", DocType.PDF, 1L)

        val result = FakeDocumentTextExtractor().extract(
            document,
            File("lease.pdf"),
            onStage = { stages += it },
            onProgress = { completed, total -> progress = completed to total },
        )

        assertEquals(listOf(ProcessingStage.EXTRACTING_TEXT), stages)
        assertEquals(1 to 1, progress)
        assertEquals("page text", result.pages.single().text)
    }
}
