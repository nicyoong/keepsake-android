package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DocumentDateExtractorTest {

    private fun fields(text: String, order: DateOrder = DateOrder.UNKNOWN): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        )
        return DocumentDateExtractor().extract(
            ExtractionContext("d1", index, DocumentCategory.GENERAL, order),
        )
    }

    @Test
    fun `document effective and expiration dates are normalized to iso`() {
        val result = fields(
            "Date: 2026-01-05\nEffective Date: 1 February 2026\nExpiry Date: 31/12/2026",
        )
        assertEquals("2026-01-05", result.first { it.name == FieldNames.DOCUMENT_DATE }.value)
        assertEquals("2026-02-01", result.first { it.name == FieldNames.EFFECTIVE_DATE }.value)
        assertEquals("2026-12-31", result.first { it.name == FieldNames.EXPIRATION_DATE }.value)
    }

    @Test
    fun `an ambiguous date keeps low confidence and a review note`() {
        val field = fields("Date: 04/05/2026").single { it.name == FieldNames.DOCUMENT_DATE }
        assertEquals(Confidence.LOW, field.confidence)
        assertNotNull(field.note)
        assertEquals(LocalDate.of(2026, 5, 4), LocalDate.parse(field.normalizedValue))
    }
}
