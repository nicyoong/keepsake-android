package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldLabelsTest {

    @Test
    fun `every field name has a human label`() {
        val constants = FieldNames::class.java.declaredFields
            .filter { it.type == String::class.java }
            .map { it.get(FieldNames) as String }
        constants.forEach { name ->
            assertTrue("missing label for $name", FieldLabels.containsKey(name))
        }
    }

    @Test
    fun `labels are readable and stable`() {
        assertEquals("Invoice number", FieldLabels[FieldNames.INVOICE_NUMBER])
        assertEquals("Policy holder", FieldLabels[FieldNames.POLICY_HOLDER])
    }
}
