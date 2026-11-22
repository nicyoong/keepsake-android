package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvoiceExtractorTest {

    private val text = """
        INVOICE
        Invoice No: INV-2026-0042
        Issuer: Northwind Supply Sdn Bhd
        Bill To: Example Design Studio
        Issue Date: 2026-01-12
        Due Date: 2026-02-11
        Subtotal: RM 1,000.00
        Tax: RM 100.00
        Total: RM 1,100.00
        Payment Reference: INV-2026-0042
    """.trimIndent()

    private fun fields(): Map<String, ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return InvoiceExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.INVOICE))
            .associateBy { it.name }
    }

    @Test
    fun `invoice identity and parties are extracted`() {
        val fields = fields()
        assertEquals("INV-2026-0042", fields[FieldNames.INVOICE_NUMBER]?.value)
        assertEquals("Northwind Supply Sdn Bhd", fields[FieldNames.ISSUER]?.value)
        assertEquals("Example Design Studio", fields[FieldNames.RECIPIENT]?.value)
    }

    @Test
    fun `invoice dates and amounts stay exact`() {
        val fields = fields()
        assertEquals("2026-01-12", fields[FieldNames.ISSUE_DATE]?.value)
        assertEquals("2026-02-11", fields[FieldNames.DUE_DATE]?.value)
        assertEquals("1000.00", fields[FieldNames.SUBTOTAL]?.value)
        assertEquals("100.00", fields[FieldNames.TAX]?.value)
        assertEquals("1100.00", fields[FieldNames.TOTAL]?.value)
        assertEquals("MYR", fields[FieldNames.TOTAL]?.currency)
    }

    @Test
    fun `every extracted invoice field points at its source line`() {
        val fields = fields()
        assertTrue(fields.values.all { it.evidence != null })
        assertEquals(9, fields.size)
    }
}
