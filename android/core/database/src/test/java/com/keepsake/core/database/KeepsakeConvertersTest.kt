package com.keepsake.core.database

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class KeepsakeConvertersTest {

    private val converters = KeepsakeConverters()

    @Test
    fun `date only values round trip as ISO text`() {
        val stored = converters.fromLocalDate(LocalDate.of(2024, 1, 15))

        assertEquals("2024-01-15", stored)
        assertEquals(LocalDate.of(2024, 1, 15), converters.toLocalDate(stored))
    }

    @Test
    fun `absent dates stay null`() {
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }
}
