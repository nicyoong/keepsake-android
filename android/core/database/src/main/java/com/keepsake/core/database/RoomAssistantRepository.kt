package com.keepsake.core.database

import com.keepsake.domain.assistant.AiProcessingPolicy
import com.keepsake.domain.assistant.AnswerStatus
import com.keepsake.domain.assistant.AssistantAnswer
import com.keepsake.domain.assistant.AssistantConversation
import com.keepsake.domain.assistant.AssistantExecutionRecord
import com.keepsake.domain.assistant.AssistantIntent
import com.keepsake.domain.assistant.AssistantMessage
import com.keepsake.domain.assistant.AssistantPolicyRepository
import com.keepsake.domain.assistant.AssistantRepository
import com.keepsake.domain.assistant.FeedbackRating
import com.keepsake.domain.assistant.MessageRole
import com.keepsake.domain.assistant.MessageStatus
import com.keepsake.domain.intelligence.DocumentCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Room backed account scoped assistant persistence. Document content is referenced by id and snippet only. */
class RoomAssistantRepository(private val dao: AssistantDao, private val clock: () -> Long = { System.currentTimeMillis() }) : AssistantRepository, AssistantPolicyRepository {
    private val json = Json { ignoreUnknownKeys = true }

    override fun observeConversations(accountId: String): Flow<List<AssistantConversation>> =
        dao.observeConversations(accountId).map { list -> list.map { it.toConversation() } }

    override fun observeMessages(accountId: String, conversationId: String): Flow<List<AssistantMessage>> =
        dao.observeMessages(accountId, conversationId).map { list -> list.map { it.toMessage() } }

    override suspend fun conversation(accountId: String, conversationId: String): AssistantConversation? =
        dao.conversation(accountId, conversationId)?.toConversation()

    override suspend fun createConversation(accountId: String, title: String, at: Long): AssistantConversation {
        val created = AssistantConversation("conv-${at}-${dao.observeConversations(accountId).hashCode()}", accountId, title, at, at)
        dao.insertConversation(AssistantConversationEntity(created.id, accountId, title, at, at, null, null))
        return created
    }

    override suspend fun renameConversation(accountId: String, conversationId: String, title: String, at: Long): Boolean =
        dao.rename(accountId, conversationId, title, at) > 0

    override suspend fun deleteConversation(accountId: String, conversationId: String): Boolean =
        dao.deleteConversation(accountId, conversationId) > 0

    override suspend fun clearContext(accountId: String, conversationId: String, at: Long): Boolean =
        dao.clearContext(accountId, conversationId, at) > 0

    override suspend fun appendMessage(accountId: String, message: AssistantMessage): Boolean {
        dao.conversation(accountId, message.conversationId) ?: return false
        val clientId = message.clientMessageId
        if (clientId != null && dao.message(message.id)?.clientMessageId == clientId) return false
        if (clientId != null && dao.assistantByClientId(message.conversationId, clientId) != null) return false
        dao.saveMessage(message.toEntity(accountId))
        dao.touch(message.conversationId, message.createdAt)
        return true
    }

    override suspend fun saveAnswer(accountId: String, message: AssistantMessage): Boolean {
        dao.conversation(accountId, message.conversationId) ?: return false
        dao.saveMessage(message.toEntity(accountId))
        dao.deleteCitations(message.id)
        message.answer?.citations?.let { citations ->
            dao.saveCitations(citations.map {
                AssistantCitationEntity(it.id, message.id, accountId, it.documentId, it.documentVersion, it.pageNumber, it.fieldId, it.evidenceId, it.snippet.take(500), it.sourceType.name, it.sourceVerified, it.documentTitle)
            })
        }
        dao.touch(message.conversationId, message.updatedAt)
        return true
    }

    override suspend fun markMessageStatus(accountId: String, messageId: String, status: MessageStatus, at: Long): Boolean {
        val message = dao.message(messageId) ?: return false
        if (dao.conversation(accountId, message.conversationId) == null) return false
        return dao.markStatus(messageId, status.name, at) > 0
    }

    override suspend fun messageByClientId(accountId: String, conversationId: String, clientMessageId: String): AssistantMessage? {
        if (dao.conversation(accountId, conversationId) == null) return null
        return dao.assistantByClientId(conversationId, clientMessageId)?.toMessage()
    }

    override suspend fun saveExecution(record: AssistantExecutionRecord): Boolean {
        dao.saveExecution(AssistantExecutionEntity(record.id, record.accountId, record.conversationId, record.messageId, record.intent.name, record.providerId, record.retrievedCount, record.evidenceCoverage, record.citationValidity, record.retrievalLatencyMs, record.providerLatencyMs, record.totalLatencyMs, record.promptTokens, record.completionTokens, record.failedRetrievals, record.status.name, record.createdAt))
        return true
    }

    override suspend fun saveFeedback(accountId: String, messageId: String, rating: FeedbackRating, at: Long): Boolean {
        val message = dao.message(messageId) ?: return false
        if (dao.conversation(accountId, message.conversationId) == null) return false
        dao.saveFeedback(AssistantFeedbackEntity(messageId, accountId, rating.name, at))
        return true
    }

    override suspend fun purgeExpired(accountId: String, now: Long, retentionDays: Int): Int =
        dao.deleteExpiredConversations(accountId, now - retentionDays * 86_400_000L)

    override suspend fun get(accountId: String): AiProcessingPolicy {
        val entity = dao.policy(accountId) ?: return AiProcessingPolicy()
        return runCatching {
            AiProcessingPolicy(entity.allowRemoteProcessing, entity.providerId, entity.retentionDays, entity.excludedDocumentIds.split(',').filter { it.isNotBlank() }.toSet(), entity.sensitiveCategories.split(',').filter { it.isNotBlank() }.map { DocumentCategory.valueOf(it) }.toSet())
        }.getOrDefault(AiProcessingPolicy())
    }

    override suspend fun save(accountId: String, policy: AiProcessingPolicy) {
        dao.savePolicy(AssistantPolicyEntity(accountId, policy.allowRemoteProcessing, policy.providerId, policy.retentionDays, policy.excludedDocumentIds.joinToString(","), policy.sensitiveCategories.joinToString(",") { it.name }))
    }

    private fun AssistantConversationEntity.toConversation() = AssistantConversation(id, accountId, title, createdAt, updatedAt, summary, contextClearedAt)
    private fun AssistantMessageEntity.toMessage() = AssistantMessage(id, conversationId, MessageRole.valueOf(role), text, MessageStatus.valueOf(status), createdAt, updatedAt, answerJson?.let { runCatching { json.decodeFromString<AssistantAnswer>(it) }.getOrNull() }, clientMessageId)
    private fun AssistantMessage.toEntity(accountId: String) = AssistantMessageEntity(id, conversationId, accountId, role.name, text, status.name, createdAt, updatedAt, clientMessageId, answer?.let { json.encodeToString(it) })
}
