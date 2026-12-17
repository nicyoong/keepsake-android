package com.keepsake.domain.assistant

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationContextTest {
    @Test
    fun `an empty context carries no unresolved reference data`() {
        assertTrue(ConversationContext().isEmpty)
        assertFalse(ConversationContext(lastCitedDocumentIds = listOf("doc-1")).isEmpty)
        assertFalse(ConversationContext(turns = listOf(ContextTurn("m1", MessageRole.USER, "hello"))).isEmpty)
    }
}
