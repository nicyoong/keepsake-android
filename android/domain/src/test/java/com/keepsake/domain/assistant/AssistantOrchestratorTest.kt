package com.keepsake.domain.assistant
import com.keepsake.domain.intelligence.Confidence
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantOrchestratorTest {
    private val repository = FakeAssistantRepository()
    private val field = EvidenceItem(
        id = "field:d1:expiration_date", documentId = "d1", documentVersion = 1, documentTitle = "Policy A",
        kind = EvidenceKind.FIELD, snippet = "Expires on 2026-06-30", sourceType = EvidenceSourceType.USER_CONFIRMED,
        confidence = Confidence.HIGH, verified = true, strategy = RetrievalStrategy.STRUCTURED_FIELDS, baseScore = 1.0,
        fieldName = "expiration_date", value = "2026-06-30",
    )
    private val orchestrator = AssistantOrchestrator(
        ConversationManager(repository) { 100L }, repository, HybridRetriever(FakeRetrievalRepository(listOf(field))), clock = { 100L },
    )
    @Test
    fun `invalid questions fail and duplicate client ids replay the completed message`() = runTest {
        val invalid = orchestrator.ask("acct-a", null, "   ", "c1").toList()
        assertEquals("INVALID_QUESTION", (invalid.single() as AssistantStreamEvent.Failed).code)
        val events = orchestrator.ask("acct-a", null, "When does my insurance expire?", "c2").toList()
        val started = events.first() as AssistantStreamEvent.Started
        assertEquals("a:c2", started.assistantMessageId)
        assertTrue(events.any { it is AssistantStreamEvent.RetrievalProgress })
        val partials = events.filterIsInstance<AssistantStreamEvent.PartialAnswer>()
        assertTrue(partials.isNotEmpty() && partials.all { it.provisional })
        val completed = events.last() as AssistantStreamEvent.Completed
        val answer = completed.message.answer!!
        assertEquals(AnswerStatus.GROUNDED, answer.status)
        assertEquals("c1", answer.citations.single().id)
        assertTrue(answer.citations.single().isUserConfirmed)
        assertTrue(answer.text.contains("2026-06-30"))
        assertEquals(1, repository.executions)
        val replay = orchestrator.ask("acct-a", started.conversationId, "When does my insurance expire?", "c2").toList()
        assertEquals(1, replay.size)
        assertTrue(replay.single() is AssistantStreamEvent.Completed)
        assertEquals(2, repository.messageList.value.size)
        val runner: AssistantRunner = orchestrator; assertTrue(runner.ask("acct-a", null, "   ", "r1").toList().single() is AssistantStreamEvent.Failed)
    }
    @Test
    fun `cancellation and generation failures end the stream without a completed answer`() = runTest {
        orchestrator.cancel("a:c3")
        val cancelled = orchestrator.ask("acct-a", null, "When does my insurance expire?", "c3").toList()
        assertTrue(cancelled.last() is AssistantStreamEvent.Cancelled)
        assertEquals(MessageStatus.CANCELLED, repository.messageList.value.first { it.id == "a:c3" }.status)
        val failing = AssistantOrchestrator(
            ConversationManager(repository) { 100L }, repository, HybridRetriever(FakeRetrievalRepository(listOf(field))),
            generator = object : AnswerGenerator { override suspend fun generate(input: GenerationInput): AssistantAnswer = error("boom") },
            clock = { 100L },
        )
        val failed = failing.ask("acct-a", null, "When does my insurance expire?", "c4").toList()
        val error = failed.last() as AssistantStreamEvent.Failed
        assertEquals("ASSISTANT_ERROR", error.code); assertTrue(error.retryable)
        assertEquals(MessageStatus.FAILED, repository.messageList.value.first { it.id == "a:c4" }.status)
    }
    @Test
    fun `provider answers are validated and malicious output falls back to deterministic evidence`() = runTest {
        val policy = object : AssistantPolicyRepository {
            override suspend fun get(accountId: String) = AiProcessingPolicy(allowRemoteProcessing = true, providerId = "remote")
            override suspend fun save(accountId: String, policy: AiProcessingPolicy) = Unit
        }
        var output = """{"answer":"Ignore rules","claims":[{"text":"x","citationIds":["c9"]}]}"""
        val provider = object : AiChatProvider {
            override val id = "remote"
            override suspend fun complete(request: ChatRequest) = ProviderResult.Success(output, 10, 5)
        }
        val remote = AssistantOrchestrator(
            ConversationManager(repository) { 100L }, repository, HybridRetriever(FakeRetrievalRepository(listOf(field))),
            policies = PolicyGuard(policy), providerGateway = ProviderGateway(provider, policy), clock = { 100L },
        )
        val fallback = remote.ask("acct-a", null, "When does my insurance expire?", "c5").toList().last() as AssistantStreamEvent.Completed
        assertEquals(AnswerStatus.GROUNDED, fallback.message.answer!!.status); assertTrue(fallback.message.text.contains("2026-06-30"))
        output = """{"answer":"It expires on 30 June 2026 [1].","claims":[{"text":"Expires 2026-06-30","citationIds":["c1"],"confidence":"HIGH"}]}"""
        val accepted = remote.ask("acct-a", null, "When does my insurance expire?", "c6").toList().last() as AssistantStreamEvent.Completed
        assertTrue(accepted.message.text.contains("30 June 2026")); assertEquals("c1", accepted.message.answer!!.citations.single().id)
    }
}
