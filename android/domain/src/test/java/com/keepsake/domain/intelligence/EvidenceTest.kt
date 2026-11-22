package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceTest {

    @Test
    fun `evidence keeps its page chunk quote and offsets`() {
        val evidence = Evidence(2, "d1:c1", 4, 9, "Total")
        assertEquals(2, evidence.pageNumber)
        assertEquals("d1:c1", evidence.chunkId)
        assertEquals("Tota", evidence.quote.substring(0, 4))
    }

    @Test
    fun `negative offsets are refused`() {
        assertTrue(runCatching { Evidence(1, "d1:c1", -1, 2, "x") }.isFailure)
    }

    @Test
    fun `an end before the start is refused`() {
        assertTrue(runCatching { Evidence(1, "d1:c1", 5, 4, "x") }.isFailure)
    }
}
