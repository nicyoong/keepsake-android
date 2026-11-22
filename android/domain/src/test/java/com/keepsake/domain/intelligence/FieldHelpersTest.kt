package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FieldHelpersTest {

    private val index = TextIndex.of(
        listOf(Chunk("d1:c0", "d1", 1, 1, null, "Invoice No: INV-2", 0, 17, null, 1L)),
    )
    private val context = ExtractionContext("d1", index, DocumentCategory.INVOICE)

    @Test
    fun `a text field keeps its evidence`() {
        val field = context.textField(FieldNames.INVOICE_NUMBER, index.labeled("Invoice No"))!!
        assertEquals("INV-2", field.value)
        assertEquals("Invoice No: INV-2", field.evidence?.quote)
    }

    @Test
    fun `a missing label produces no field`() {
        assertNull(context.textField(FieldNames.INVOICE_NUMBER, index.labeled("Invoice Date")))
    }

    @Test
    fun `an amount field keeps exact value and currency`() {
        val amount = ExtractedAmountValue(
            BigDecimal("1250.00"),
            "1250.00",
            "MYR",
            Confidence.HIGH,
            Evidence(1, "d1:c0", 0, 17, "Invoice No: INV-2"),
            false,
        )
        val field = context.amountField(FieldNames.TOTAL, amount)
        assertEquals("1250.00", field.value)
        assertEquals("MYR", field.currency)
    }
}
