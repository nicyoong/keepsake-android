package com.keepsake.domain.assistant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantOrchestratorTest {
    private val repository = FakeAssistantRepository()
    private val orchestrator = AssistantOrchestrator(ConversationManager(repository) { 100L }, repository, clock = { 100L })
    @Test
    fun `invalid questions fail and duplicate client ids replay the completed message`() = runTest {
        val invalid = orchestrator.ask("acct-a", null, "   ", "c1").toList()
        assertEquals("INVALID_QUESTION", (invalid.single() as AssistantStreamEvent.Failed).code)
        val started = orchestrator.ask("acct-a", null, "When does my insurance expire?", "c2").toList()
        val event = started.single() as AssistantStreamEvent.Started
        assertEquals("a:c2", event.assistantMessageId); assertEquals(MessageRole.USER, repository.messageList.value.first().role)
        val answer = AssistantAnswer("Your policy expires on 2026-06-30 [1].", AnswerStatus.GROUNDED, AnswerConfidence.HIGH)
        repository.saveAnswer("acct-a", repository.messageList.value.last().copy(text = answer.text, status = MessageStatus.COMPLETE, answer = answer))
        val replay = orchestrator.ask("acct-a", event.conversationId, "When does my insurance expire?", "c2").toList()
        assertEquals(1, replay.size); assertTrue(replay.single() is AssistantStreamEvent.Completed)
        assertEquals(2, repository.messageList.value.size)
    }
}
