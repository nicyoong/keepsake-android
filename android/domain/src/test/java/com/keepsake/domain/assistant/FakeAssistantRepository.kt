package com.keepsake.domain.assistant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
class FakeAssistantRepository : AssistantRepository {
    val conversationList = MutableStateFlow<List<AssistantConversation>>(emptyList())
    val messageList = MutableStateFlow<List<AssistantMessage>>(emptyList())
    var executions = 0
    override fun observeConversations(accountId: String) = conversationList.map { list -> list.filter { it.accountId == accountId } }
    override fun observeMessages(accountId: String, conversationId: String): Flow<List<AssistantMessage>> = messageList.map { list -> list.filter { it.conversationId == conversationId } }
    override suspend fun conversation(accountId: String, conversationId: String) = conversationList.value.firstOrNull { it.id == conversationId && it.accountId == accountId }
    override suspend fun createConversation(accountId: String, title: String, at: Long): AssistantConversation {
        val created = AssistantConversation("conv-${conversationList.value.size + 1}", accountId, title, at, at); conversationList.value += created; return created
    }
    override suspend fun renameConversation(accountId: String, conversationId: String, title: String, at: Long) = error("unused")
    override suspend fun deleteConversation(accountId: String, conversationId: String) = error("unused")
    override suspend fun clearContext(accountId: String, conversationId: String, at: Long) = error("unused")
    override suspend fun appendMessage(accountId: String, message: AssistantMessage): Boolean {
        if (conversation(accountId, message.conversationId) == null || messageList.value.any { it.id == message.id }) return false
        messageList.value += message; return true
    }
    override suspend fun saveAnswer(accountId: String, message: AssistantMessage): Boolean {
        if (conversation(accountId, message.conversationId) == null) return false
        messageList.value = messageList.value.filterNot { it.id == message.id } + message; return true
    }
    override suspend fun markMessageStatus(accountId: String, messageId: String, status: MessageStatus, at: Long): Boolean {
        val found = messageList.value.firstOrNull { it.id == messageId } ?: return false
        messageList.value = messageList.value.map { if (it.id == messageId) it.copy(status = status, updatedAt = at) else it }
        return conversation(accountId, found.conversationId) != null
    }
    override suspend fun messageByClientId(accountId: String, conversationId: String, clientMessageId: String): AssistantMessage? =
        if (conversation(accountId, conversationId) == null) null else messageList.value.firstOrNull { it.conversationId == conversationId && it.clientMessageId == clientMessageId && it.role == MessageRole.ASSISTANT }
    override suspend fun saveExecution(record: AssistantExecutionRecord): Boolean { executions++; return true }
    override suspend fun saveFeedback(accountId: String, messageId: String, rating: FeedbackRating, at: Long) = error("unused")
    override suspend fun purgeExpired(accountId: String, now: Long, retentionDays: Int) = error("unused")
}
