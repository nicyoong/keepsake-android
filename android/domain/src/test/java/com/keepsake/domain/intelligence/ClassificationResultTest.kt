package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificationResultTest {

    @Test
    fun `a rule result records its signal names`() {
        val result = ClassificationResult(
            DocumentCategory.INVOICE,
            Confidence.HIGH,
            ExtractionMethod.RULE,
            false,
            listOf("invoice heading", "invoice number"),
        )
        assertEquals("invoice number", result.rationale.last())
        assertEquals(ExtractionMethod.RULE, result.method)
    }

    @Test
    fun `an empty input still carries the file name`() {
        val input = ClassificationInput("", "bank-statement.pdf")
        assertTrue(input.text.isEmpty())
        assertEquals("bank-statement.pdf", input.fileName)
    }
}
