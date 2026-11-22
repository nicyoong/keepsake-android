package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WrittenDateParserTest {

    @Test
    fun `iso dates are parsed`() {
        val date = WrittenDateParser.findAll("Issued 2026-01-12").single()
        assertEquals(LocalDate.of(2026, 1, 12), date.date)
        assertFalse(date.ambiguous)
    }

    @Test
    fun `dates with a written month are parsed`() {
        val dates = WrittenDateParser.findAll("Due 12 January 2026, signed January 12, 2026")
        assertEquals(
            listOf(LocalDate.of(2026, 1, 12), LocalDate.of(2026, 1, 12)),
            dates.map { it.date },
        )
    }

    @Test
    fun `an invalid date is ignored`() {
        assertTrue(WrittenDateParser.findAll("31 February 2026").isEmpty())
    }
}
