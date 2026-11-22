package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificationDecisionTest {

    private fun decide(text: String) = ClassificationDecision.decide(
        ClassificationScoring.score(text, DefaultClassificationRules.all),
        text.isNotBlank(),
    )

    @Test
    fun `strong invoice signals reach high confidence`() {
        val result = decide(
            "INVOICE\nInvoice No: INV-1\nBill To: Ada\nDue Date: 2026-02-01\nSubtotal 10.00",
        )
        assertEquals(DocumentCategory.INVOICE, result.category)
        assertEquals(Confidence.HIGH, result.confidence)
        assertFalse(result.reviewRequired)
    }

    @Test
    fun `a receipt with two signals is medium confidence`() {
        val result = decide("RECEIPT\nCashier: Sam")
        assertEquals(DocumentCategory.RECEIPT, result.category)
        assertEquals(Confidence.MEDIUM, result.confidence)
    }

    @Test
    fun `a tie is low confidence and asks for review`() {
        val result = decide("INVOICE RECEIPT")
        assertEquals(DocumentCategory.INVOICE, result.category)
        assertEquals(Confidence.LOW, result.confidence)
        assertTrue(result.reviewRequired)
    }

    @Test
    fun `blank text is unknown and prose without signals is general`() {
        assertTrue(decide("  ").reviewRequired)
        assertEquals(DocumentCategory.UNKNOWN, decide("  ").category)
        assertEquals(DocumentCategory.GENERAL, decide("A note about the weekend").category)
    }
}
