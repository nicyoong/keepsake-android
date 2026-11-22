package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AmountExtractorTest {

    private fun extractor(text: String, currency: String? = null): AmountExtractor {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        )
        return AmountExtractor(index, currency)
    }

    @Test
    fun `a written currency on the line earns high confidence`() {
        val value = extractor("Total: RM 1,250.00").labeled("Total")!!
        assertEquals(BigDecimal("1250.00"), value.value)
        assertEquals("MYR", value.currency)
        assertEquals(Confidence.HIGH, value.confidence)
        assertEquals("Total: RM 1,250.00", value.evidence.quote)
    }

    @Test
    fun `a document currency earns medium confidence`() {
        val value = extractor("Total: 1,250.00", "MYR").labeled("Total")!!
        assertEquals("MYR", value.currency)
        assertEquals(Confidence.MEDIUM, value.confidence)
    }

    @Test
    fun `an amount with no currency is low confidence`() {
        assertEquals(Confidence.LOW, extractor("Total: 1,250.00").labeled("Total")!!.confidence)
    }

    @Test
    fun `a line without an amount yields nothing`() {
        assertNull(extractor("Total: pending").labeled("Total"))
    }
}
