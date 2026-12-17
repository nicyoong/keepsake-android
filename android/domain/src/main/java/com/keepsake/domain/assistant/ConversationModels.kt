package com.keepsake.domain.assistant

import kotlinx.serialization.Serializable

@Serializable
enum class MessageRole { USER, ASSISTANT, SYSTEM }

@Serializable
enum class MessageStatus { PENDING, STREAMING, COMPLETE, FAILED, CANCELLED }

/** One persistent conversation owned by an account. Context can be cleared without deleting history. */
data class AssistantConversation(
    val id: String,
    val accountId: String,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val summary: String? = null,
    val contextClearedAt: Long? = null,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank()) { "conversation identity is required" }
        require(title.isNotBlank() && title.length <= MAX_TITLE) { "conversation title is invalid" }
        require(updatedAt >= createdAt) { "conversation time must move forward" }
    }

    companion object {
        const val MAX_TITLE = 120
    }
}

/** One stored message. A completed assistant message always carries its validated answer. */
data class AssistantMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val text: String,
    val status: MessageStatus,
    val createdAt: Long,
    val updatedAt: Long = createdAt,
    val answer: AssistantAnswer? = null,
    val clientMessageId: String? = null,
) {
    init {
        require(id.isNotBlank() && conversationId.isNotBlank()) { "message identity is required" }
        require(text.length <= MAX_TEXT) { "message text is too long" }
        require(role != MessageRole.USER || text.isNotBlank()) { "a user message needs text" }
        require(role != MessageRole.ASSISTANT || status != MessageStatus.COMPLETE || answer != null) {
            "a complete answer needs content"
        }
        require(clientMessageId == null || clientMessageId.isNotBlank()) { "client message id must not be blank" }
    }

    val isComplete: Boolean get() = status == MessageStatus.COMPLETE

    companion object {
        const val MAX_TEXT = 20_000
    }
}
