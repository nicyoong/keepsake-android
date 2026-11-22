package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
class BankStatementExtractorTest {

    private val text = """
        BANK STATEMENT
        Financial Institution: Example Bank Berhad
        Account Holder: Ada Lovelace
        Account Number: 1234 5678 9012 6789
        Statement Period: 2026-01-01 to 2026-01-31
        Opening Balance: RM 5,000.00
        Closing Balance: RM 4,250.50
    """.trimIndent()

    private fun fields(): Map<String, ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return BankStatementExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.BANK_STATEMENT))
            .associateBy { it.name }
    }

    @Test
    fun `institution holder and period are extracted`() {
        val fields = fields()
        assertEquals("Example Bank Berhad", fields[FieldNames.INSTITUTION]?.value)
        assertEquals("Ada Lovelace", fields[FieldNames.ACCOUNT_HOLDER]?.value)
        assertEquals("2026-01-01", fields[FieldNames.PERIOD_START]?.value)
        assertEquals("2026-01-31", fields[FieldNames.PERIOD_END]?.value)
    }

    @Test
    fun `balances keep exact decimals`() {
        val fields = fields()
        assertEquals("5000.00", fields[FieldNames.OPENING_BALANCE]?.value)
        assertEquals("4250.50", fields[FieldNames.CLOSING_BALANCE]?.value)
    }

    @Test
    fun `the full account number is never stored`() {
        val account = fields()[FieldNames.ACCOUNT_MASKED]!!.value
        assertEquals("****6789", account)
        assertFalse(text.contains(account))
    }
}
