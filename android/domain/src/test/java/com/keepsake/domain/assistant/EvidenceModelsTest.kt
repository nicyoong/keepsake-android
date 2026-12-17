package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EvidenceModelsTest {
    private fun item(page: Int? = 2, snippet: String = "Total RM 1,100.00", currency: String? = "MYR") = EvidenceItem(
        id = "field:d1:f1", documentId = "d1", documentVersion = 1, documentTitle = "Invoice A",
        kind = EvidenceKind.FIELD, snippet = snippet, sourceType = EvidenceSourceType.MACHINE_EXTRACTED,
        confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, pageNumber = page, currency = currency,
    )

    @Test
    fun `a valid evidence item keeps its source identity`() {
        val evidence = item()
        assertFalse(evidence.isUserConfirmed)
        assertFalse(evidence.isInferred)
        assertTrue(evidence.snippet.contains("RM 1,100.00"))
    }

    @Test
    fun `invalid page, currency and oversized snippets are rejected`() {
        assertTrue(runCatching { item(page = 0) }.isFailure)
        assertTrue(runCatching { item(currency = "rm") }.isFailure)
        assertTrue(runCatching { item(snippet = "x".repeat(601)) }.isFailure)
    }
}
