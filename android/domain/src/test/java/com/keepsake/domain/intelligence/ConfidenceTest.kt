package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class ConfidenceTest {

    @Test
    fun `confidence degrades by one step`() {
        assertEquals(Confidence.MEDIUM, Confidence.HIGH.degraded())
        assertEquals(Confidence.LOW, Confidence.MEDIUM.degraded())
    }

    @Test
    fun `low and unverified values do not degrade further`() {
        assertEquals(Confidence.LOW, Confidence.LOW.degraded())
        assertEquals(Confidence.UNVERIFIED, Confidence.UNVERIFIED.degraded())
    }
}
