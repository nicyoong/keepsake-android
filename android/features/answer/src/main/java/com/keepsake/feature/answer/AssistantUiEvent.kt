package com.keepsake.feature.answer

/** One shot UI effects emitted by the assistant view model. */
sealed interface AssistantUiEvent {
    data class OpenDocument(val documentId: String, val page: Int?, val snippet: String?) : AssistantUiEvent
}
