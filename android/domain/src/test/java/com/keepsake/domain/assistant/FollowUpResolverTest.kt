package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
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
        lastCategories = setOf(DocumentCategory.INSURANCE),
        lastSearchText = "vehicle",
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

    @Test
    fun `asset references and comparisons use validated context only`() {
        val vehicle = resolver.resolve(query("Show me that vehicle"), context) as FollowUpResolution.Resolved
        assertEquals("vehicle", vehicle.query.parameters.searchText)
        assertTrue(resolver.resolve(query("Show me that vehicle"), ConversationContext()) is FollowUpResolution.Clarification)
        val single = context.copy(lastCitedDocumentIds = listOf("doc-a"))
        val compare = resolver.resolve(query("Compare it with another policy"), single) as FollowUpResolution.Resolved
        assertEquals(AssistantIntent.COMPARISON, compare.query.intent)
        assertEquals(listOf("doc-a"), compare.query.parameters.documentIds)
    }
}
