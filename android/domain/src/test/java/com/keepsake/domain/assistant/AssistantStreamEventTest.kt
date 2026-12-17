package com.keepsake.domain.assistant

import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantStreamEventTest {
    @Test
    fun `progress and partial events validate their bounds`() {
        val progress = AssistantStreamEvent.RetrievalProgress(RetrievalStrategy.KEYWORD_SEARCH, 1, 3)
        assertTrue(progress.total > progress.completed)
        assertTrue(runCatching { progress.copy(completed = 4) }.isFailure)
        assertTrue(AssistantStreamEvent.PartialAnswer("working").provisional)
        assertTrue(runCatching { AssistantStreamEvent.PartialAnswer(" ") }.isFailure)
    }

    @Test
    fun `a completed event must contain a complete assistant message`() {
        val pending = AssistantMessage("a1", "c1", MessageRole.ASSISTANT, "", MessageStatus.PENDING, 5L)
        assertTrue(runCatching { AssistantStreamEvent.Completed(pending) }.isFailure)
        val answer = AssistantAnswer("Grounded answer", AnswerStatus.GROUNDED, AnswerConfidence.MEDIUM)
        val complete = AssistantMessage("a1", "c1", MessageRole.ASSISTANT, answer.text, MessageStatus.COMPLETE, 5L, answer = answer)
        assertTrue(AssistantStreamEvent.Completed(complete).message.isComplete)
    }
}
