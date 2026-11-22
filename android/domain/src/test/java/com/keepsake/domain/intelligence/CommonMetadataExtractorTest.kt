package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommonMetadataExtractorTest {

    private fun fields(text: String): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        )
        return CommonMetadataExtractor().extract(
            ExtractionContext("d1", index, DocumentCategory.GENERAL),
        )
    }

    @Test
    fun `a labelled title and reference are preferred and evidenced`() {
        val result = fields("Title: Annual summary\nReference Number: REF-9")
        assertEquals("Annual summary", result.first { it.name == FieldNames.TITLE }.value)
        val reference = result.first { it.name == FieldNames.REFERENCE }
        assertEquals("REF-9", reference.value)
        assertEquals("Reference Number: REF-9", reference.evidence?.quote)
    }

    @Test
    fun `the first line is a medium confidence title fallback`() {
        val title = fields("Quarterly notes\nMore text").first { it.name == FieldNames.TITLE }
        assertEquals("Quarterly notes", title.value)
        assertEquals(Confidence.MEDIUM, title.confidence)
    }

    @Test
    fun `a missing title is not invented`() {
        assertTrue(fields("   ").none { it.name == FieldNames.TITLE })
    }
}
