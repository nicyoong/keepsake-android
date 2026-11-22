package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CurrencyRegistryTest {

    @Test
    fun `a written code is reported as is`() {
        assertEquals("MYR", CurrencyRegistry.detect("Total 125.00 MYR"))
        assertEquals("USD", CurrencyRegistry.detect("Amount: 20.00 USD"))
    }

    @Test
    fun `symbols map to a supported code`() {
        assertEquals("MYR", CurrencyRegistry.detect("RM 1,250.00"))
        assertEquals("EUR", CurrencyRegistry.detect("Total 10.00 €"))
    }

    @Test
    fun `unsupported text reports no currency`() {
        assertNull(CurrencyRegistry.detect("Total 10.00 credits"))
    }

    @Test
    fun `a dominant currency is only returned when it is unique`() {
        assertEquals("MYR", CurrencyRegistry.dominant(listOf("RM 10", "RM 20", "USD 5")))
        assertNull(CurrencyRegistry.dominant(listOf("RM 10", "USD 20")))
    }
}
