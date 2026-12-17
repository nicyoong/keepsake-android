package com.keepsake.feature.answer

import com.keepsake.core.model.Document
import com.keepsake.domain.assistant.AiProcessingPolicy
import com.keepsake.domain.assistant.AssistantConversation
import com.keepsake.domain.assistant.AssistantMessage
import com.keepsake.domain.assistant.CitationRef

/** Everything the assistant screen renders. All state changes arrive from the view model. */
data class AssistantUiState(
    val conversations: List<AssistantConversation> = emptyList(),
    val activeConversationId: String? = null,
    val messages: List<AssistantMessage> = emptyList(),
    val documents: List<Document> = emptyList(),
    val input: String = "",
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val retrievalStatus: String? = null,
    val errorMessage: String? = null,
    val canRetry: Boolean = false,
    val policy: AiProcessingPolicy = AiProcessingPolicy(),
    val selectedCitation: CitationRef? = null,
    val showConversations: Boolean = false,
    val showSettings: Boolean = false,
) {
    val activeConversation: AssistantConversation?
        get() = conversations.firstOrNull { it.id == activeConversationId }

    val isEmpty: Boolean
        get() = messages.isEmpty() && !isStreaming && errorMessage == null

    val streamingProvisional: Boolean
        get() = isStreaming && streamingText.isNotBlank()

    val canSend: Boolean
        get() = input.isNotBlank() && !isStreaming
}
