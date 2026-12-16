package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantAnswerTest {
    private val left = CitationRef(
        "c1", "d1", 1, "Total RM 1,100.00", EvidenceSourceType.MACHINE_EXTRACTED, true, pageNumber = 1,
    )
    private val right = CitationRef(
        "c2", "d2", 1, "Total RM 990.00", EvidenceSourceType.MACHINE_EXTRACTED, true, pageNumber = 1,
    )

    @Test
    fun `an answer rejects a claim that cites unknown evidence`() {
        val claim = Claim("k1", "The total is RM 1,100.00", listOf("missing"))
        assertTrue(runCatching {
            AssistantAnswer("Total [1]", AnswerStatus.GROUNDED, AnswerConfidence.HIGH, listOf(claim), listOf(left))
        }.isFailure)
        val valid = AssistantAnswer(
            "Total [1]", AnswerStatus.GROUNDED, AnswerConfidence.HIGH,
            listOf(Claim("k1", "The total is RM 1,100.00", listOf("c1"))), listOf(left),
        )
        assertEquals("d1", valid.citation("c1")?.documentId)
    }

    @Test
    fun `a contradiction needs two documents and a final answer is never partial`() {
        val conflict = AnswerContradiction("Total", left, right, "The two documents state different totals.")
        assertTrue(conflict.explanation.isNotBlank())
        assertTrue(runCatching { AnswerContradiction("Total", left, left, "same") }.isFailure)
        assertTrue(runCatching {
            AssistantAnswer("partial", AnswerStatus.PARTIAL, AnswerConfidence.LOW)
        }.isFailure)
        assertTrue(AssistantAnswer("working", AnswerStatus.PARTIAL, AnswerConfidence.LOW, isProvisional = true).isProvisional)
    }
}
