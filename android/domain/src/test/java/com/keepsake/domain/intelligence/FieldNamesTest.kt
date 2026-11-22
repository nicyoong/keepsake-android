package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldNamesTest {

    private val constants = FieldNames::class.java.declaredFields
        .filter { it.type == String::class.java }
        .map { it.get(FieldNames) as String }

    @Test
    fun `field names are unique and non blank`() {
        assertTrue(constants.size >= 30)
        assertEquals(constants.size, constants.distinct().size)
        assertTrue(constants.none { it.isBlank() })
    }

    @Test
    fun `field names are stable codes`() {
        assertTrue(FieldNames.INVOICE_NUMBER in constants)
        assertEquals("total_amount", FieldNames.TOTAL)
    }
}
