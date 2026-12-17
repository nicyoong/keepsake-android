package com.keepsake.domain.assistant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class ConversationManagerTest {
    private class MemoryRepository : AssistantRepository {
        val conversations = MutableStateFlow<List<AssistantConversation>>(emptyList())
        override fun observeConversations(accountId: String) = conversations.map { list -> list.filter { it.accountId == accountId } }
        override fun observeMessages(accountId: String, conversationId: String): Flow<List<AssistantMessage>> = error("unused")
        override suspend fun conversation(accountId: String, conversationId: String) = conversations.value.firstOrNull { it.id == conversationId && it.accountId == accountId }
        override suspend fun createConversation(accountId: String, title: String, at: Long): AssistantConversation {
            val created = AssistantConversation("c${conversations.value.size + 1}", accountId, title, at, at)
            conversations.value += created; return created
        }
        override suspend fun renameConversation(accountId: String, conversationId: String, title: String, at: Long): Boolean {
            val found = conversation(accountId, conversationId) ?: return false
            conversations.value = conversations.value.map { if (it.id == found.id) it.copy(title = title, updatedAt = at) else it }
            return true
        }
        override suspend fun deleteConversation(accountId: String, conversationId: String): Boolean {
            if (conversation(accountId, conversationId) == null) return false
            conversations.value = conversations.value.filterNot { it.id == conversationId }; return true
        }
        override suspend fun clearContext(accountId: String, conversationId: String, at: Long) = error("unused")
        override suspend fun appendMessage(accountId: String, message: AssistantMessage) = error("unused")
        override suspend fun saveAnswer(accountId: String, message: AssistantMessage) = error("unused")
        override suspend fun markMessageStatus(accountId: String, messageId: String, status: MessageStatus, at: Long) = error("unused")
        override suspend fun messageByClientId(accountId: String, conversationId: String, clientMessageId: String): AssistantMessage? = error("unused")
        override suspend fun saveExecution(record: AssistantExecutionRecord) = error("unused")
        override suspend fun saveFeedback(accountId: String, messageId: String, rating: FeedbackRating, at: Long) = error("unused")
        override suspend fun purgeExpired(accountId: String, now: Long, retentionDays: Int) = error("unused")
    }
    @Test
    fun `conversations are created, renamed and deleted within account scope`() = runTest {
        val repository = MemoryRepository()
        val manager = ConversationManager(repository) { 100L }
        val created = manager.ensure("acct-a", null, "  When   does my policy expire?  ")
        assertEquals("When does my policy expire?", created.title)
        assertTrue(manager.rename("acct-a", created.id, "Insurance"))
        assertFalse(manager.rename("acct-b", created.id, "Hijack"))
        assertTrue(manager.delete("acct-a", created.id))
        assertFalse(manager.delete("acct-a", created.id))
        assertEquals(ConversationManager.DEFAULT_TITLE, manager.create("acct-a", "   ").title)
    }
}
