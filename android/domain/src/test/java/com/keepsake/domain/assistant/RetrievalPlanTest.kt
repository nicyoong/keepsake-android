package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetrievalPlanTest {
    private fun evidence(id: String, document: String) = EvidenceItem(
        id = id,
        documentId = document,
        documentVersion = 1,
        documentTitle = "Document $document",
        kind = EvidenceKind.FIELD,
        snippet = "Total 100.00",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED,
        confidence = Confidence.MEDIUM,
        verified = true,
        strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0,
        fieldName = "total_amount",
    )

    @Test
    fun `personal plans need a strategy and general plans may skip retrieval`() {
        assertTrue(runCatching {
            RetrievalPlan(AssistantIntent.FIELD_LOOKUP, emptyList(), QueryParameters(), "none")
        }.isFailure)
        val general = RetrievalPlan(AssistantIntent.GENERAL_INFORMATION, emptyList(), QueryParameters(), "general")
        assertTrue(general.strategies.isEmpty())
    }

    @Test
    fun `results enforce the plan limit and unique evidence ids`() {
        val plan = RetrievalPlan(AssistantIntent.FIELD_LOOKUP, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(), "fields", limit = 1)
        assertEquals("a", RetrievalResult(plan, listOf(evidence("e1", "a"))).byDocument().keys.single())
        assertTrue(runCatching { RetrievalResult(plan, listOf(evidence("e1", "a"), evidence("e2", "b"))) }.isFailure)
        assertTrue(runCatching { RetrievalResult(plan.copy(limit = 2), listOf(evidence("e1", "a"), evidence("e1", "b"))) }.isFailure)
    }
}
