package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IntelligenceComponentsTest {

    @Test
    fun `every specialized category has an extractor`() {
        val categories = IntelligenceComponents.extractors().mapNotNull { it.category }.toSet()
        assertTrue(categories.contains(DocumentCategory.INVOICE))
        assertTrue(categories.contains(DocumentCategory.BANK_STATEMENT))
        assertTrue(categories.contains(DocumentCategory.INSURANCE))
    }

    @Test
    fun `common extractors and both recognizers are present`() {
        val extractors = IntelligenceComponents.extractors()
        assertEquals(3, extractors.count { it.category == null })
        assertEquals(2, IntelligenceComponents.recognizers().size)
    }
}
