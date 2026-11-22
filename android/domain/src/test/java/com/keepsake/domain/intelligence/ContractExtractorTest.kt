package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContractExtractorTest {

    private val text = """
        SERVICE AGREEMENT
        This agreement is between Example Design Studio and Northwind Supply Sdn Bhd.
        Contract Reference: SA-2026-7
        Effective Date: 2026-01-01
        Expiration Date: 2026-12-31
        Renewal Date: 2026-11-30
        Contract Value: RM 24,000.00
    """.trimIndent()

    private fun fields(): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return ContractExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.CONTRACT))
    }

    @Test
    fun `the title is extracted`() {
        assertEquals(
            "SERVICE AGREEMENT",
            fields().first { it.name == FieldNames.CONTRACT_TITLE }.value,
        )
    }

    @Test
    fun `contract dates and reference are normalized`() {
        val fields = fields().associateBy { it.name }
        assertEquals("2026-01-01", fields[FieldNames.EFFECTIVE_DATE]?.value)
        assertEquals("2026-12-31", fields[FieldNames.EXPIRATION_DATE]?.value)
        assertEquals("2026-11-30", fields[FieldNames.RENEWAL_DATE]?.value)
        assertEquals("SA-2026-7", fields[FieldNames.CONTRACT_REFERENCE]?.value)
    }

    @Test
    fun `a monetary obligation keeps exact value and evidence`() {
        val money = fields().single { it.name == FieldNames.MONETARY_OBLIGATION }
        assertEquals("24000.00", money.value)
        assertEquals("MYR", money.currency)
        assertTrue(money.evidence!!.quote.startsWith("Contract Value"))
    }
}
