package com.keepsake.domain.assistant

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DateRangeParserTest {
    private val today = LocalDate.of(2026, 6, 15)

    @Test
    fun `relative years become civil date ranges`() {
        assertEquals(
            DateBound(LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31)),
            DateRangeParser.parse("maintenance last year", today),
        )
        assertEquals(
            DateBound(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)),
            DateRangeParser.parse("spending this year", today),
        )
    }

    @Test
    fun `rolling day windows and explicit years are parsed`() {
        assertEquals(
            DateBound(today.minusDays(30), today),
            DateRangeParser.parse("receipts last 30 days", today),
        )
        assertEquals(
            DateBound(today, today.plusDays(90)),
            DateRangeParser.parse("contracts expiring soon", today),
        )
        assertEquals(
            DateBound(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)),
            DateRangeParser.parse("policies in 2024", today),
        )
        assertNull(DateRangeParser.parse("my latest invoice", today))
    }
}
