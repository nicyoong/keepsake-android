package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtractionContextTest {

    private fun context(text: String) = ExtractionContext(
        documentId = "d1",
        index = TextIndex.of(listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L))),
        category = DocumentCategory.INVOICE,
    )

    @Test
    fun `a field uses its shared name label and document`() {
        val field = context("RM 10").field(
            FieldNames.TOTAL,
            "10.00",
            Confidence.HIGH,
            currency = "MYR",
        )
        assertEquals("Total amount", field.label)
        assertEquals("d1", field.documentId)
        assertEquals("MYR", field.currency)
    }

    @Test
    fun `the dominant written currency is available to extractors`() {
        assertEquals("MYR", context("RM 10\nRM 20\nUSD 5").currency)
    }
}
