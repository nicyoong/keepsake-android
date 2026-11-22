package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassifierContractsTest {

    @Test
    fun `a rule keeps its category weight and pattern`() {
        val rule = ClassificationRule(
            DocumentCategory.INVOICE,
            "heading",
            3,
            Regex("invoice", RegexOption.IGNORE_CASE),
        )
        assertEquals(DocumentCategory.INVOICE, rule.category)
        assertTrue(rule.pattern.containsMatchIn("INVOICE"))
    }

    @Test
    fun `an unsupported weight is refused`() {
        assertTrue(
            runCatching {
                ClassificationRule(DocumentCategory.INVOICE, "bad", 5, Regex("x"))
            }.isFailure,
        )
    }

    @Test
    fun `an optional provider may decline`() {
        val provider = object : ClassificationProvider {
            override fun classify(input: ClassificationInput): ClassificationResult? = null
        }
        assertNull(provider.classify(ClassificationInput("text")))
    }
}
