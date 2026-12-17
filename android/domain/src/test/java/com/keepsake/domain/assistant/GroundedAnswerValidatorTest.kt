package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GroundedAnswerValidatorTest {
    private val item = EvidenceItem(
        id = "field:d1:f1", documentId = "d1", documentVersion = 1, documentTitle = "Policy A",
        kind = EvidenceKind.FIELD, snippet = "Expires on 2026-06-30", sourceType = EvidenceSourceType.MACHINE_EXTRACTED,
        confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, fieldName = "expiration_date", fieldId = "f1", pageNumber = 2, value = "2026-06-30",
    )
    private val retrieval = RetrievalResult(
        RetrievalPlan(AssistantIntent.FIELD_LOOKUP, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(), "test"),
        listOf(item),
    )

    @Test
    fun `a grounded answer that matches retrieved evidence passes`() {
        val citation = EvidenceCitations.citation("c1", item)
        val answer = AssistantAnswer(
            "Expires on 30 June 2026 [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH,
            listOf(Claim("k1", "Expires 2026-06-30", listOf("c1"))), listOf(citation),
        )
        val outcome = GroundedAnswerValidator().validate(answer, retrieval)
        assertTrue(outcome.valid)
        assertEquals(answer, outcome.answer)
    }

    @Test
    fun `a fabricated citation or page rejects the answer`() {
        val fake = EvidenceCitations.citation("c1", item).copy(evidenceId = "field:missing")
        val answer = AssistantAnswer(
            "Fact [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH,
            listOf(Claim("k1", "fact", listOf("c1"))), listOf(fake),
        )
        val outcome = GroundedAnswerValidator().validate(answer, retrieval)
        assertFalse(outcome.valid)
        assertEquals(listOf("c1"), outcome.invalidCitations)
        assertEquals(AnswerStatus.UNSUPPORTED, outcome.answer.status)
        val wrongPage = answer.copy(citations = listOf(EvidenceCitations.citation("c1", item).copy(pageNumber = 9)))
        assertFalse(GroundedAnswerValidator().validate(wrongPage, retrieval).valid)
    }

    @Test
    fun `a claim without citations is rejected`() {
        val citation = EvidenceCitations.citation("c1", item)
        val answer = AssistantAnswer(
            "Fact [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH,
            listOf(Claim("k1", "unsupported", emptyList()), Claim("k2", "fact", listOf("c1"))), listOf(citation),
        )
        val outcome = GroundedAnswerValidator().validate(answer, retrieval)
        assertFalse(outcome.valid)
        assertEquals(listOf("k1"), outcome.rejectedClaims)
    }
}
