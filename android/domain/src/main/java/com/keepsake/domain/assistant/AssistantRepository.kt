package com.keepsake.domain.assistant

import kotlinx.coroutines.flow.Flow

enum class FeedbackRating { HELPFUL, NOT_HELPFUL, CORRECTION }

/** Account scoped persistence for conversations, messages, citations and executions. */
interface AssistantRepository {
    fun observeConversations(accountId: String): Flow<List<AssistantConversation>>
    fun observeMessages(accountId: String, conversationId: String): Flow<List<AssistantMessage>>
    suspend fun conversation(accountId: String, conversationId: String): AssistantConversation?
    suspend fun createConversation(accountId: String, title: String, at: Long): AssistantConversation
    suspend fun renameConversation(accountId: String, conversationId: String, title: String, at: Long): Boolean
    suspend fun deleteConversation(accountId: String, conversationId: String): Boolean
    suspend fun clearContext(accountId: String, conversationId: String, at: Long): Boolean
    suspend fun appendMessage(accountId: String, message: AssistantMessage): Boolean
    suspend fun saveAnswer(accountId: String, message: AssistantMessage): Boolean
    suspend fun markMessageStatus(accountId: String, messageId: String, status: MessageStatus, at: Long): Boolean
    suspend fun messageByClientId(accountId: String, conversationId: String, clientMessageId: String): AssistantMessage?
    suspend fun saveExecution(record: AssistantExecutionRecord): Boolean
    suspend fun saveFeedback(accountId: String, messageId: String, rating: FeedbackRating, at: Long): Boolean
    suspend fun purgeExpired(accountId: String, now: Long, retentionDays: Int): Int
}
