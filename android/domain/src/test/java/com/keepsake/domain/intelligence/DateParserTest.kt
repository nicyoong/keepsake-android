package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DateParserTest {

    @Test
    fun `written and numeric dates are returned in reading order`() {
        val dates = DateParser.findAll("Issued 2026-01-12 and due 12 January 2026")
        assertEquals(
            listOf(LocalDate.of(2026, 1, 12), LocalDate.of(2026, 1, 12)),
            dates.map { it.date },
        )
    }

    @Test
    fun `an ambiguous numeric date asks for an explicit order`() {
        val date = DateParser.findAll("Due 04/05/2026").single()
        assertEquals(true, date.ambiguous)
    }

    @Test
    fun `a date only value formats as iso without an instant`() {
        assertEquals("2026-02-01", DateParser.format(LocalDate.of(2026, 2, 1)))
    }
}
