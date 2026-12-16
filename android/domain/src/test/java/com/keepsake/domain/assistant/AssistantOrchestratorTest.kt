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
}
