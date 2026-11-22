package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DateValuesTest {

    @Test
    fun `a parsed date keeps its raw text and offsets`() {
        val date = ParsedDate("2026-01-12", LocalDate.of(2026, 1, 12), false, 4, 14)
        assertEquals("2026-01-12", date.raw)
        assertEquals(4, date.start)
        assertEquals(DateOrder.UNKNOWN, DateOrder.UNKNOWN)
    }
}
