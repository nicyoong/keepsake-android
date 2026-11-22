package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentCategoryTest {

    @Test
    fun `a stored code maps back to its category`() {
        assertEquals(DocumentCategory.INVOICE, DocumentCategory.fromCode("INVOICE"))
        assertEquals(DocumentCategory.BANK_STATEMENT, DocumentCategory.fromCode("BANK_STATEMENT"))
    }

    @Test
    fun `an unknown code reports null`() {
        assertNull(DocumentCategory.fromCode("NOT_A_CATEGORY"))
    }

    @Test
    fun `every category has a human label`() {
        assertEquals("Insurance document", DocumentCategory.INSURANCE.label)
        assertEquals(14, DocumentCategory.entries.size)
    }
}
