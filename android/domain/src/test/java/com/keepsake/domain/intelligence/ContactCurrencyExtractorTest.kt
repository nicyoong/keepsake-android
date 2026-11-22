package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactCurrencyExtractorTest {

    private fun fields(text: String): List<ExtractedField> {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        )
        return ContactCurrencyExtractor().extract(
            ExtractionContext("d1", index, DocumentCategory.GENERAL),
        )
    }

    @Test
    fun `an email is kept as contact evidence`() {
        val contact = fields("Contact: hello@example.com").single { it.name == FieldNames.CONTACT }
        assertEquals("hello@example.com", contact.value)
        assertEquals("Contact: hello@example.com", contact.evidence?.quote)
    }

    @Test
    fun `a written currency is extracted with its line`() {
        val currency = fields("Total: MYR 20.00").single { it.name == FieldNames.CURRENCY }
        assertEquals("MYR", currency.value)
        assertEquals(Confidence.MEDIUM, currency.confidence)
    }

    @Test
    fun `contact and currency are not invented`() {
        assertTrue(fields("A plain note").isEmpty())
    }
}
