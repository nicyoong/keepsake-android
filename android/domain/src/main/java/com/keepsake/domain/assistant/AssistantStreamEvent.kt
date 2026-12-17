package com.keepsake.domain.assistant

/** Events of one assistant run. A partial answer is never a verified final answer. */
sealed interface AssistantStreamEvent {
    data class Started(
        val correlationId: String,
        val conversationId: String,
        val userMessageId: String,
        val assistantMessageId: String,
    ) : AssistantStreamEvent

    data class RetrievalProgress(
        val strategy: RetrievalStrategy,
        val completed: Int,
        val total: Int,
    ) : AssistantStreamEvent {
        init {
            require(total >= 1 && completed in 0..total) { "progress must be within the plan" }
        }
    }

    data class PartialAnswer(
        val text: String,
        val provisional: Boolean = true,
    ) : AssistantStreamEvent {
        init {
            require(text.isNotBlank()) { "a partial answer needs text" }
        }
    }

    data class Citations(
        val citations: List<CitationRef>,
        val contradictions: List<AnswerContradiction>,
    ) : AssistantStreamEvent

    data class Completed(val message: AssistantMessage) : AssistantStreamEvent {
        init {
            require(message.role == MessageRole.ASSISTANT && message.status == MessageStatus.COMPLETE) {
                "a completed event needs a complete assistant message"
            }
        }
    }

    data class Failed(
        val assistantMessageId: String?,
        val code: String,
        val message: String,
        val retryable: Boolean,
    ) : AssistantStreamEvent {
        init {
            require(code.isNotBlank() && message.isNotBlank()) { "a failure needs a code and a message" }
        }
    }

    data class Cancelled(val assistantMessageId: String?) : AssistantStreamEvent
}
