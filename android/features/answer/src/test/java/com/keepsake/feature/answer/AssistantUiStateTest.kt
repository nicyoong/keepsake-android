package com.keepsake.feature.answer
import com.keepsake.domain.assistant.AssistantConversation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class AssistantUiStateTest {
    @Test
    fun `state derives active conversation, provisional streaming and send readiness`() {
        val conversation = AssistantConversation("c1", "acct-a", "Policy", 1L, 1L)
        val state = AssistantUiState(conversations = listOf(conversation), activeConversationId = "c1", input = "When does it expire?")
        assertEquals(conversation, state.activeConversation)
        assertTrue(state.isEmpty)
        assertTrue(state.canSend)
        assertFalse(state.streamingProvisional)
        val streaming = state.copy(isStreaming = true, streamingText = "Your policy expires")
        assertTrue(streaming.streamingProvisional)
        assertFalse(streaming.canSend)
        assertFalse(streaming.isEmpty)
        assertFalse(state.copy(errorMessage = "failed").isEmpty)
    }
}
