package com.keepsake.domain.intelligence

import com.keepsake.core.model.Chunk
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateExtractorTest {

    private fun extractor(text: String, order: DateOrder = DateOrder.UNKNOWN): DateExtractor {
        val index = TextIndex.of(
            listOf(Chunk("d1:c0", "d1", 0, 1, null, text, 0, text.length, null, 1L)),
        )
        return DateExtractor(index, order)
    }

    @Test
    fun `a written date after a label is high confidence`() {
        val value = extractor("Due Date: 12 January 2026").labeled("Due Date")!!
        assertEquals(LocalDate.of(2026, 1, 12), value.date)
        assertEquals(Confidence.HIGH, value.confidence)
        assertEquals("Due Date: 12 January 2026", value.evidence.quote)
    }

    @Test
    fun `an ambiguous numeric date is low confidence`() {
        val value = extractor("Due Date: 04/05/2026").labeled("Due Date")!!
        assertTrue(value.ambiguous)
        assertEquals(Confidence.LOW, value.confidence)
    }

    @Test
    fun `a missing label returns no value`() {
        assertNull(extractor("Total: 10.00").labeled("Due Date"))
    }
}
