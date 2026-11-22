package com.keepsake.domain.intelligence

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DecimalParserTest {

    @Test
    fun `grouped and plain amounts parse exactly`() {
        assertEquals(BigDecimal("1250.00"), DecimalParser.parse("1,250.00"))
        assertEquals(BigDecimal("1250.00"), DecimalParser.parse("1250.00"))
    }

    @Test
    fun `a european decimal comma keeps its cents`() {
        assertEquals(BigDecimal("1250.50"), DecimalParser.parse("1.250,50"))
        assertEquals(BigDecimal("1250.00"), DecimalParser.parse("1250,00"))
    }

    @Test
    fun `too many decimals are rejected instead of rounded`() {
        assertNull(DecimalParser.parse("12.345"))
        assertNull(DecimalParser.parse("1,2,3"))
    }

    @Test
    fun `a negative amount keeps its sign`() {
        assertEquals(BigDecimal("-5.25"), DecimalParser.parse("-5.25"))
    }

    @Test
    fun `a bare decimal comma is ambiguous`() {
        assertTrue(DecimalParser.isAmbiguous("1250,00"))
        assertEquals(false, DecimalParser.isAmbiguous("1,250.00"))
    }
}
