package com.keepsake.domain.intelligence

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NumericDateParserTest {

    @Test
    fun `an explicit order resolves a numeric date`() {
        val text = "Due 04/05/2026"
        assertEquals(
            LocalDate.of(2026, 5, 4),
            NumericDateParser.findAll(text, DateOrder.DAY_FIRST).single().date,
        )
        assertEquals(
            LocalDate.of(2026, 4, 5),
            NumericDateParser.findAll(text, DateOrder.MONTH_FIRST).single().date,
        )
    }

    @Test
    fun `an unknown order keeps a possibly ambiguous date visible`() {
        val date = NumericDateParser.findAll("Due 04/05/2026", DateOrder.UNKNOWN).single()
        assertTrue(date.ambiguous)
        assertEquals(LocalDate.of(2026, 5, 4), date.date)
    }

    @Test
    fun `a value above twelve forces its component`() {
        val date = NumericDateParser.findAll("Due 25/05/2026", DateOrder.UNKNOWN).single()
        assertFalse(date.ambiguous)
        assertEquals(LocalDate.of(2026, 5, 25), date.date)
    }

    @Test
    fun `an impossible calendar date is ignored`() {
        assertTrue(NumericDateParser.findAll("31/02/2026", DateOrder.UNKNOWN).isEmpty())
    }
}
