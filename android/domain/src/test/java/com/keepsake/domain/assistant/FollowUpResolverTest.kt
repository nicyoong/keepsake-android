package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FollowUpResolverTest {
    private val resolver = FollowUpResolver()

    private fun query(text: String): InterpretedQuery =
        (QueryUnderstanding().understand(text) as UnderstandingResult.Ready).query

    private val context = ConversationContext(
        turns = listOf(ContextTurn("m1", MessageRole.ASSISTANT, "It expires soon.")),
        lastCitedDocumentIds = listOf("doc-a", "doc-b"),
    )

    @Test
    fun `document references resolve from the last cited documents`() {
        val second = resolver.resolve(query("Show me the second policy"), context) as FollowUpResolution.Resolved
        assertEquals(listOf("doc-b"), second.query.parameters.documentIds)
        assertEquals(AssistantIntent.DOCUMENT_SEARCH, second.query.intent)
        val ambiguous = resolver.resolve(query("Show me that document"), context) as FollowUpResolution.Clarification
        assertTrue(ambiguous.question.contains("Which document"))
    }

    @Test
    fun `missing references ask for clarification and unrelated queries stay unchanged`() {
        assertTrue(resolver.resolve(query("Show me that document"), ConversationContext()) is FollowUpResolution.Clarification)
        val unrelated = query("When does my insurance expire")
        assertEquals(FollowUpResolution.Resolved(unrelated), resolver.resolve(unrelated, context))
        val single = context.copy(lastCitedDocumentIds = listOf("doc-a"))
        val resolved = resolver.resolve(query("Show me the policy"), single) as FollowUpResolution.Resolved
        assertEquals(listOf("doc-a"), resolved.query.parameters.documentIds)
    }
}
