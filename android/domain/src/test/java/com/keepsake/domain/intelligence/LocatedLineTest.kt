package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class LocatedLineTest {

    @Test
    fun `a line maps to evidence with its full span`() {
        val line = LocatedLine(2, "d1:c1", "Total 10.00", 40)
        val evidence = line.evidence()
        assertEquals(40, evidence.start)
        assertEquals(51, evidence.end)
        assertEquals("Total 10.00", evidence.quote)
        assertEquals(2, evidence.pageNumber)
    }
}
