package com.keepsake.domain.intelligence

import java.math.BigDecimal
import org.junit.Assert.assertEquals
import org.junit.Test

class ParsedAmountTest {

    @Test
    fun `an amount keeps its scale and currency`() {
        val amount = ParsedAmount("1,250.00", BigDecimal("1250.00"), "MYR", false, 0, 8)
        assertEquals("1250.00", amount.value.toPlainString())
        assertEquals("MYR", amount.currency)
    }
}
