package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class LabeledTextTest {

    @Test
    fun `evidence covers the labelled line`() {
        val found = LabeledText(
            label = "Total",
            line = LocatedLine(1, "d1:c0", "Total: 10.00", 0),
            value = "10.00",
            valueStart = 7,
            valueEnd = 12,
        )
        assertEquals("Total: 10.00", found.evidence.quote)
        assertEquals(0, found.evidence.start)
    }
}
