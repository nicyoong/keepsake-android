package com.keepsake.domain.assistant
import com.keepsake.domain.intelligence.Confidence
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeterministicAnswerGeneratorTest {
    private val generator = DeterministicAnswerGenerator()
    private fun field(id: String, name: String = "expiration_date", value: String = "2026-06-30") = EvidenceItem(
        id = id, documentId = "d1", documentVersion = 1, documentTitle = "Policy A", kind = EvidenceKind.FIELD, snippet = "Expires on $value",
        sourceType = EvidenceSourceType.MACHINE_EXTRACTED, confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS,
        baseScore = 1.0, fieldName = name, value = value)
    private fun input(intent: AssistantIntent, items: List<EvidenceItem>): GenerationInput {
        val query = InterpretedQuery("question", "question", intent, QueryParameters(fieldNames = setOf("expiration_date")))
        val plan = RetrievalPlan(intent, listOf(RetrievalStrategy.STRUCTURED_FIELDS), query.parameters, "test")
        return GenerationInput("acct-a", query, RetrievalResult(plan, items))
    }
    @Test
    fun `a grounded field answer cites real evidence and notes its source type`() = runTest {
        val answer = generator.generate(input(AssistantIntent.FIELD_LOOKUP, listOf(field("e1"))))
        assertEquals(AnswerStatus.GROUNDED, answer.status)
        assertEquals("c1", answer.citations.single().id)
        assertEquals("e1", answer.citations.single().evidenceId)
        assertTrue(answer.text.contains("extracted automatically"))
        assertTrue(answer.claims.all { it.citationIds.isNotEmpty() })
    }
    @Test
    fun `missing evidence and general questions are identified explicitly`() = runTest {
        val missing = generator.generate(input(AssistantIntent.FIELD_LOOKUP, emptyList()))
        assertEquals(AnswerStatus.INSUFFICIENT_EVIDENCE, missing.status)
        assertTrue(missing.text.contains("could not find enough evidence"))
        val general = generator.generate(input(AssistantIntent.GENERAL_INFORMATION, listOf(field("e1"))))
        assertEquals(AnswerStatus.GENERAL_INFORMATION, general.status)
        assertTrue(general.citations.isEmpty())
        assertTrue(general.text.contains("never based on your documents"))
    }
    @Test
    fun `conflicting evidence is explained with both citations`() = runTest {
        val left = field("e1", "total_amount", "100.00").copy(documentId = "a", documentTitle = "Invoice A"); val right = field("e2", "total_amount", "120.00").copy(documentId = "b", documentTitle = "Invoice B")
        val conflict = EvidenceConflict("total_amount", "Total", left, right, "The sources disagree, so neither value is preferred.")
        val plan = RetrievalPlan(AssistantIntent.FIELD_LOOKUP, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(), "test")
        val query = InterpretedQuery("compare totals", "compare totals", AssistantIntent.FIELD_LOOKUP)
        val answer = generator.generate(GenerationInput("acct-a", query, RetrievalResult(plan, listOf(left, right), conflicts = listOf(conflict)), listOf(conflict)))
        assertEquals(AnswerStatus.CONTRADICTORY, answer.status); assertEquals(2, answer.citations.size)
        assertEquals(1, answer.contradictions.size); assertTrue(answer.text.contains("disagree"))
    }
    @Test
    fun `aggregation and comparison cite every contributing document`() = runTest {
        val a = field("a", "total_amount", "100.00").copy(documentId = "a", documentTitle = "Invoice A")
        val b = field("b", "total_amount", "50.00").copy(documentId = "b", documentTitle = "Receipt B")
        val plan = RetrievalPlan(AssistantIntent.AGGREGATION, listOf(RetrievalStrategy.STRUCTURED_FIELDS), QueryParameters(), "test")
        val query = InterpretedQuery("how much did i spend", "how much did i spend", AssistantIntent.AGGREGATION)
        val total = generator.generate(GenerationInput("acct-a", query, RetrievalResult(plan, listOf(a, b))))
        assertEquals(AnswerStatus.GROUNDED, total.status); assertEquals(2, total.citations.size); assertTrue(total.text.contains("150.00"))
        val compare = generator.generate(GenerationInput("acct-a", query.copy(intent = AssistantIntent.COMPARISON), RetrievalResult(plan.copy(intent = AssistantIntent.COMPARISON), listOf(a, b))))
        assertEquals(AnswerStatus.GROUNDED, compare.status)
        assertTrue(compare.text.contains("differ"))
    }
}
