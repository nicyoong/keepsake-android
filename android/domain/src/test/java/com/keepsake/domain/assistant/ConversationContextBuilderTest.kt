package com.keepsake.domain.assistant

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationContextBuilderTest {
    private fun message(id: Int, role: MessageRole, text: String, answer: AssistantAnswer? = null) =
        AssistantMessage("m$id", "c1", role, text, MessageStatus.COMPLETE, id.toLong(), answer = answer
            ?: if (role == MessageRole.ASSISTANT) AssistantAnswer(text, AnswerStatus.GROUNDED, AnswerConfidence.LOW) else null)

    @Test
    fun `context is bounded and keeps a summary of older turns`() {
        val messages = (1..12).map { index ->
            message(index, if (index % 2 == 0) MessageRole.ASSISTANT else MessageRole.USER, "turn $index ".repeat(20))
        }
        val context = ConversationContextBuilder(maxTurns = 4, maxChars = 800, summaryChars = 120).build(messages)
        assertEquals(4, context.turns.size)
        assertTrue(context.summary != null && context.summary!!.length <= 120)
        assertTrue(context.turns.sumOf { it.text.length } <= 800)
    }

    @Test
    fun `cleared context drops older messages and keeps the last cited document`() {
        val citation = CitationRef("c1", "doc-1", 1, "Expires 2026-06-30", EvidenceSourceType.MACHINE_EXTRACTED, true)
        val answer = AssistantAnswer(
            "Your policy expires on 30 June 2026 [1].", AnswerStatus.GROUNDED, AnswerConfidence.MEDIUM,
            listOf(Claim("k1", "Expires 2026-06-30", listOf("c1"))), listOf(citation),
        )
        val messages = listOf(
            message(1, MessageRole.USER, "Find my latest vehicle invoice"),
            message(2, MessageRole.ASSISTANT, "policy answer", answer),
        )
        assertTrue(ConversationContextBuilder().build(messages, clearedAt = 2L).turns.isEmpty())
        val kept = ConversationContextBuilder().build(messages)
        assertEquals(listOf("doc-1"), kept.lastCitedDocumentIds)
        assertEquals("vehicle", kept.lastSearchText)
    }
}
