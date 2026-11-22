package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialStatementExtractorTest {

    private val text = """
        FINANCIAL STATEMENT
        Company: Example Holdings Berhad
        Reporting Period: 2025-01-01 to 2025-12-31
        Total Assets: RM 2,500,000.00
        Total Liabilities: RM 900,000.00
    """.trimIndent()

    private fun fields(): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return FinancialStatementExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.FINANCIAL_STATEMENT))
    }

    @Test
    fun `the company and reporting period are extracted`() {
        val fields = fields().associateBy { it.name }
        assertEquals("Example Holdings Berhad", fields[FieldNames.ISSUING_ORG]?.value)
        assertEquals("2025-01-01", fields[FieldNames.PERIOD_START]?.value)
        assertEquals("2025-12-31", fields[FieldNames.PERIOD_END]?.value)
    }

    @Test
    fun `headline figures keep exact decimals and evidence`() {
        val amounts = fields().filter { it.name == FieldNames.AMOUNT }
        assertEquals(listOf("2500000.00", "900000.00"), amounts.map { it.value })
        assertTrue(amounts.all { it.evidence != null && it.currency == "MYR" })
    }
}
