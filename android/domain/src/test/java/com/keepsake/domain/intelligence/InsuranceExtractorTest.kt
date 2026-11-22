package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InsuranceExtractorTest {

    private val text = """
        INSURANCE POLICY
        Provider: Example Insurance Berhad
        Policy Number: PL-77881
        Policy Holder: Ada Lovelace
        Coverage Period: 2026-01-01 to 2026-12-31
        Renewal Date: 2026-12-01
        Premium: RM 1,280.00
    """.trimIndent()

    private fun fields(): Map<String, ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 1, 1, null, text, 0, text.length, null, 1L)),
        )
        return InsuranceExtractor()
            .extract(ExtractionContext("d1", index, DocumentCategory.INSURANCE))
            .associateBy { it.name }
    }

    @Test
    fun `policy identity and holder are extracted`() {
        val fields = fields()
        assertEquals("Example Insurance Berhad", fields[FieldNames.PROVIDER]?.value)
        assertEquals("PL-77881", fields[FieldNames.POLICY_NUMBER]?.value)
        assertEquals("Ada Lovelace", fields[FieldNames.POLICY_HOLDER]?.value)
    }

    @Test
    fun `coverage dates and renewal are date only values`() {
        val fields = fields()
        assertEquals("2026-01-01", fields[FieldNames.COVERAGE_START]?.value)
        assertEquals("2026-12-31", fields[FieldNames.COVERAGE_END]?.value)
        assertEquals("2026-12-01", fields[FieldNames.RENEWAL_DATE]?.value)
    }

    @Test
    fun `the premium keeps exact value and source evidence`() {
        val premium = fields()[FieldNames.PREMIUM]!!
        assertEquals("1280.00", premium.value)
        assertEquals("MYR", premium.currency)
        assertTrue(premium.evidence!!.quote.startsWith("Premium"))
    }
}
