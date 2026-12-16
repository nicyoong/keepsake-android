package com.keepsake.domain.assistant

/** Owns conversation lifecycle, bounded titles and retention cleanup. */
class ConversationManager(
    private val repository: AssistantRepository,
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    suspend fun create(accountId: String, title: String? = null): AssistantConversation =
        repository.createConversation(accountId, cleanTitle(title) ?: DEFAULT_TITLE, clock())

    suspend fun ensure(accountId: String, conversationId: String?, question: String): AssistantConversation =
        conversationId?.let { repository.conversation(accountId, it) }
            ?: repository.createConversation(accountId, cleanTitle(question) ?: DEFAULT_TITLE, clock())

    suspend fun rename(accountId: String, conversationId: String, title: String): Boolean =
        repository.renameConversation(accountId, conversationId, cleanTitle(title) ?: DEFAULT_TITLE, clock())

    suspend fun delete(accountId: String, conversationId: String): Boolean =
        repository.deleteConversation(accountId, conversationId)

    private fun cleanTitle(raw: String?): String? =
        raw?.trim()?.replace(Regex("\\s+"), " ")?.take(MAX_TITLE)?.takeIf { it.isNotBlank() }

    companion object {
        const val DEFAULT_TITLE = "New conversation"
        const val MAX_TITLE = 80
    }
}
