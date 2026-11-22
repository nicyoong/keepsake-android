package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleBasedClassifierTest {

    private val classifier = RuleBasedClassifier()
    private fun classify(text: String) = classifier.classify(ClassificationInput(text))

    @Test
    fun `invoice receipt contract bank and insurance fixtures classify`() {
        assertEquals(
            DocumentCategory.INVOICE,
            classify("INVOICE\nInvoice No: 1\nBill To: A\nDue Date: 2026-01-01\nSubtotal 1.00").category,
        )
        assertEquals(
            DocumentCategory.RECEIPT,
            classify("RECEIPT\nCashier: Sam\nPayment Method: Visa").category,
        )
        assertEquals(
            DocumentCategory.CONTRACT,
            classify("SERVICE AGREEMENT\nParties: A and B\nGoverning Law: Malaysia").category,
        )
        assertEquals(
            DocumentCategory.BANK_STATEMENT,
            classify("BANK STATEMENT\nAccount Number: 123\nOpening Balance 5.00").category,
        )
        assertEquals(
            DocumentCategory.INSURANCE,
            classify("INSURANCE POLICY\nPolicy Number: P-1\nPolicy Holder: A").category,
        )
    }

    @Test
    fun `a provider is used only after a weak local result and is capped`() {
        val provider = object : ClassificationProvider {
            override fun classify(input: ClassificationInput) = ClassificationResult(
                DocumentCategory.ACADEMIC,
                Confidence.HIGH,
                ExtractionMethod.PROVIDER,
                false,
            )
        }
        val result = RuleBasedClassifier(provider = provider).classify(ClassificationInput("unclear text"))
        assertEquals(DocumentCategory.ACADEMIC, result.category)
        assertEquals(Confidence.MEDIUM, result.confidence)
        assertTrue(result.reviewRequired)
    }

    @Test
    fun `a strong local result is not replaced by a provider`() {
        var called = false
        val provider = object : ClassificationProvider {
            override fun classify(input: ClassificationInput): ClassificationResult? {
                called = true
                return null
            }
        }
        val text = "INVOICE\nInvoice No: 1\nBill To: A\nDue Date: 2026-01-01\nSubtotal 1.00"
        val result = RuleBasedClassifier(provider = provider).classify(ClassificationInput(text))
        assertEquals(DocumentCategory.INVOICE, result.category)
        assertFalse(called)
    }
}
