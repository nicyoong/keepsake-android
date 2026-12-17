package com.keepsake.domain.assistant
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
/** Measures the deterministic assistant pipeline on the synthetic corpus. */
class AssistantEvaluationTest {
    private data class Metrics(
        val correct: Int, val total: Int, val required: Int, val recalled: Int,
        val cited: Int, val supportedCitations: Int, val claims: Int, val rejectedClaims: Int,
        val conflictsCorrect: Int, val conflictCases: Int, val followUpsCorrect: Int, val followUps: Int,
        val averageLatencyMs: Double,
    )
    private suspend fun evaluate(): Metrics {
        val corpus = AssistantEvaluationFixtures.all
        val understanding = QueryUnderstanding(); val planner = RetrievalPlanner()
        val retriever = HybridRetriever(SyntheticRetrievalRepository(corpus)); val generator = DeterministicAnswerGenerator()
        val validator = GroundedAnswerValidator(); val detector = ConflictDetector()
        var correct = 0; var required = 0; var recalled = 0; var cited = 0; var supported = 0
        var claims = 0; var rejected = 0; var conflictsCorrect = 0; var conflictCases = 0; var elapsedNs = 0L
        for (case in AssistantEvaluationFixtures.cases) {
            val query = (understanding.understand(case.question) as UnderstandingResult.Ready).query
            val plan = planner.plan(query)
            val started = System.nanoTime()
            val retrieval = retriever.retrieve("eval-account", plan, case.excludedDocumentIds)
            val conflicts = detector.detect(retrieval.items)
            val generated = generator.build(GenerationInput("eval-account", query, retrieval, conflicts))
            val outcome = validator.validate(generated, retrieval)
            elapsedNs += System.nanoTime() - started
            val answer = outcome.answer
            val answerOk = if (case.expectsInsufficient) answer.status == AnswerStatus.INSUFFICIENT_EVIDENCE else case.expectedTerms.all { it in answer.text }
            if (answerOk) correct++
            required += case.requiredEvidenceIds.size
            recalled += retrieval.items.map { it.id }.toSet().intersect(case.requiredEvidenceIds).size
            claims += generated.claims.size; rejected += outcome.rejectedClaims.size
            val allowed = retrieval.items.map { it.id }.toSet()
            cited += answer.citations.size; supported += answer.citations.count { it.evidenceId in allowed }
            conflictCases++; if (conflicts.isNotEmpty() == case.expectsConflict) conflictsCorrect++
            println("case=${case.id} plan=${plan.strategies} retrieved=${retrieval.items.map { it.id }} status=${answer.status} answerOk=$answerOk")
        }
        val resolver = FollowUpResolver(); var followCorrect = 0
        for ((question, ids, expected) in AssistantEvaluationFixtures.followUps) {
            val context = if (expected == "vehicle") ConversationContext(lastSearchText = "vehicle") else ConversationContext(lastCitedDocumentIds = ids, lastCategories = setOf(DocumentCategory.CONTRACT))
            val query = (understanding.understand(question) as UnderstandingResult.Ready).query
            when (val resolved = resolver.resolve(query, context)) {
                is FollowUpResolution.Resolved -> if (expected == "vehicle" && resolved.query.parameters.searchText == expected || expected in resolved.query.parameters.documentIds) followCorrect++
                is FollowUpResolution.Clarification -> Unit
            }
        }
        return Metrics(correct, AssistantEvaluationFixtures.cases.size, required, recalled, cited, supported, claims, rejected, conflictsCorrect, conflictCases, followCorrect, AssistantEvaluationFixtures.followUps.size, elapsedNs / 1_000_000.0 / AssistantEvaluationFixtures.cases.size)
    }
    @Test
    fun `synthetic evaluation meets measured correctness, evidence, citation, conflict and follow up thresholds`() = runTest {
        val m = evaluate()
        val correctness = m.correct.toDouble() / m.total
        val recall = if (m.required == 0) 1.0 else m.recalled.toDouble() / m.required
        val citationPrecision = if (m.cited == 0) 1.0 else m.supportedCitations.toDouble() / m.cited
        val unsupportedRate = if (m.claims == 0) 0.0 else m.rejectedClaims.toDouble() / m.claims
        val conflictAccuracy = m.conflictsCorrect.toDouble() / m.conflictCases
        val followUpAccuracy = m.followUpsCorrect.toDouble() / m.followUps
        println("evaluation: cases=${m.total} answerCorrectness=$correctness evidenceRecall=$recall citationPrecision=$citationPrecision unsupportedClaimRate=$unsupportedRate conflictAccuracy=$conflictAccuracy followUpAccuracy=$followUpAccuracy citations=${m.supportedCitations}/${m.cited} claims=${m.claims} avgLatencyMs=${m.averageLatencyMs}")
        assertEquals(1.0, correctness, 0.0001)
        assertEquals(1.0, recall, 0.0001)
        assertEquals(1.0, citationPrecision, 0.0001)
        assertEquals(0.0, unsupportedRate, 0.0001)
        assertEquals(1.0, conflictAccuracy, 0.0001)
        assertEquals(1.0, followUpAccuracy, 0.0001)
    }
}
