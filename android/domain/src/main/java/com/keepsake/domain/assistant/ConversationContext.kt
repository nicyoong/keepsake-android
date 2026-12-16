package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory

/** One bounded turn kept for follow-up resolution and answer synthesis. */
data class ContextTurn(
    val messageId: String,
    val role: MessageRole,
    val text: String,
    val documentIds: List<String> = emptyList(),
)

/** Bounded conversation context. A previous answer is never evidence for a new answer. */
data class ConversationContext(
    val summary: String? = null,
    val turns: List<ContextTurn> = emptyList(),
    val lastCitedDocumentIds: List<String> = emptyList(),
    val lastCategories: Set<DocumentCategory> = emptySet(),
    val lastSearchText: String? = null,
    val lastEntityName: String? = null,
) {
    val isEmpty: Boolean
        get() = turns.isEmpty() && summary == null && lastCitedDocumentIds.isEmpty() && lastSearchText == null
}
