package com.keepsake.domain.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationModelsTest {
    @Test
    fun `a conversation keeps account ownership and ordered times`() {
        val conversation = AssistantConversation("c1", "acct-a", "Insurance", 10L, 20L)
        assertFalse(conversation.title.isBlank())
        assertTrue(runCatching { conversation.copy(updatedAt = 5L) }.isFailure)
        assertTrue(runCatching { conversation.copy(accountId = "") }.isFailure)
        assertTrue(runCatching { conversation.copy(title = "x".repeat(121)) }.isFailure)
    }

    @Test
    fun `a complete assistant message must carry a validated answer`() {
        val user = AssistantMessage("m1", "c1", MessageRole.USER, "When does it expire?", MessageStatus.COMPLETE, 10L)
        assertTrue(user.isComplete)
        assertTrue(runCatching {
            AssistantMessage("m2", "c1", MessageRole.ASSISTANT, "", MessageStatus.COMPLETE, 11L)
        }.isFailure)
        val pending = AssistantMessage(
            "m3", "c1", MessageRole.ASSISTANT, "", MessageStatus.PENDING, 12L, clientMessageId = "client-1",
        )
        assertFalse(pending.isComplete)
        assertTrue(runCatching { pending.copy(clientMessageId = " ") }.isFailure)
    }
}
