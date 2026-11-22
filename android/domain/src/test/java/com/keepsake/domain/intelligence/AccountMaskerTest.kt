package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountMaskerTest {

    @Test
    fun `a long account number keeps only the last four digits`() {
        assertEquals("****6789", AccountMasker.mask("1234 5678 9012 6789"))
        assertEquals("****4321", AccountMasker.mask("MY00-1234-4321"))
    }

    @Test
    fun `a short identifier is kept as written`() {
        assertEquals("1234", AccountMasker.mask("1234"))
    }
}
