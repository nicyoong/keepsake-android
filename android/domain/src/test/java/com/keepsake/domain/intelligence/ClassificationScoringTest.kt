package com.keepsake.domain.intelligence

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassificationScoringTest {

    private fun score(text: String) =
        ClassificationScoring.score(text, DefaultClassificationRules.all)

    @Test
    fun `signals are summed per category`() {
        val invoice = score("INVOICE\nInvoice No: 1").first { it.category == DocumentCategory.INVOICE }
        assertEquals(6, invoice.score)
        assertEquals(listOf("invoice heading", "invoice number"), invoice.signals)
    }

    @Test
    fun `categories are ordered by score and none are invented`() {
        val scores = score("INVOICE\nInvoice No: 1\nBill To: A")
        assertEquals(DocumentCategory.INVOICE, scores.first().category)
        assertTrue(scores.all { it.score > 0 })
    }
}
