package com.keepsake.domain.intelligence

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmountParserTest {

    @Test
    fun `amounts keep exact decimal precision and currency`() {
        val amount = AmountParser.findAll("Total: RM 1,250.00").single()
        assertEquals(BigDecimal("1250.00"), amount.value)
        assertEquals("MYR", amount.currency)
        assertEquals(false, amount.ambiguous)
    }

    @Test
    fun `a european decimal comma is parsed without losing cents`() {
        val amount = AmountParser.findAll("Betrag: 1.250,50 EUR").single()
        assertEquals(BigDecimal("1250.50"), amount.value)
        assertEquals("EUR", amount.currency)
    }

    @Test
    fun `a bare decimal comma is marked ambiguous`() {
        val amount = AmountParser.findAll("Total 1250,00").single()
        assertEquals(BigDecimal("1250.00"), amount.value)
        assertTrue(amount.ambiguous)
    }

    @Test
    fun `a currency suffix is attached`() {
        assertEquals("USD", AmountParser.findAll("Paid 20.00 USD").single().currency)
    }
}
