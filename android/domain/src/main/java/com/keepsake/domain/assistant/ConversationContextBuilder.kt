package com.keepsake.domain.assistant

/** Builds a bounded window from stored messages, excluding turns before a context clear. */
class ConversationContextBuilder(
    private val understanding: QueryUnderstanding = QueryUnderstanding(),
    private val maxTurns: Int = 6,
    private val maxChars: Int = 2000,
    private val summaryChars: Int = 400,
) {
    fun build(messages: List<AssistantMessage>, clearedAt: Long? = null): ConversationContext {
        val usable = messages.filter { it.status == MessageStatus.COMPLETE && it.text.isNotBlank() }
            .filter { clearedAt == null || it.createdAt > clearedAt }
            .sortedBy { it.createdAt }
        if (usable.isEmpty()) return ConversationContext()
        val recent = mutableListOf<ContextTurn>()
        var used = 0
        for (message in usable.asReversed()) {
            if (recent.size >= maxTurns) break
            val text = message.text.take(MAX_TURN_CHARS)
            if (recent.isNotEmpty() && used + text.length > maxChars) break
            val ids = message.answer?.citations?.map { it.documentId }?.distinct().orEmpty()
            recent += ContextTurn(message.id, message.role, text, ids)
            used += text.length
        }
        val turns = recent.asReversed()
        val included = turns.map { it.messageId }.toSet()
        val summary = usable.filterNot { it.id in included }.takeLast(3)
            .joinToString(" ") { "${it.role.name.lowercase()}: ${it.text.take(80)}" }
            .take(summaryChars).ifBlank { null }
        val cited = usable.asReversed().firstOrNull {
            it.role == MessageRole.ASSISTANT && !it.answer?.citations.isNullOrEmpty()
        }?.answer?.citations?.map { it.documentId }?.distinct().orEmpty()
        val lastUser = usable.lastOrNull { it.role == MessageRole.USER }
        val interpreted = lastUser?.let { understanding.understand(it.text) }
            ?.let { it as? UnderstandingResult.Ready }?.query
        return ConversationContext(
            summary = summary,
            turns = turns,
            lastCitedDocumentIds = cited,
            lastCategories = interpreted?.parameters?.categories.orEmpty(),
            lastSearchText = interpreted?.parameters?.searchText,
            lastEntityName = interpreted?.parameters?.entityName,
        )
    }

    companion object {
        const val MAX_TURN_CHARS = 400
    }
}
