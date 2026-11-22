package com.keepsake.domain.intelligence

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrencyCodesTest {

    @Test
    fun `common currencies are supported`() {
        assertTrue(CurrencyCodes.isSupported("MYR"))
        assertTrue(CurrencyCodes.isSupported("USD"))
        assertTrue(CurrencyCodes.isSupported("EUR"))
    }

    @Test
    fun `an unknown code is not supported`() {
        assertFalse(CurrencyCodes.isSupported("XXX"))
        assertFalse(CurrencyCodes.isSupported("myr"))
    }
}
