package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptExtractorTest {

    private val text = """
        RECEIPT
        Merchant: Corner Cafe
        Transaction Date: 2026-03-04
        Payment Method: Visa
        Total: RM 42.50
        Transaction Reference: TXN-88
    """.trimIndent()

    private fun fields(): Map<String, ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return ReceiptExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.RECEIPT))
            .associateBy { it.name }
    }

    @Test
    fun `receipt identity and transaction date are extracted`() {
        val fields = fields()
        assertEquals("Corner Cafe", fields[FieldNames.MERCHANT]?.value)
        assertEquals("2026-03-04", fields[FieldNames.TRANSACTION_DATE]?.value)
        assertEquals("TXN-88", fields[FieldNames.TRANSACTION_REFERENCE]?.value)
    }

    @Test
    fun `total and payment method are only reported when written`() {
        val fields = fields()
        assertEquals("42.50", fields[FieldNames.TOTAL]?.value)
        assertEquals("MYR", fields[FieldNames.TOTAL]?.currency)
        assertEquals("Visa", fields[FieldNames.PAYMENT_METHOD]?.value)
        assertTrue(fields.values.all { it.evidence != null })
    }
}
