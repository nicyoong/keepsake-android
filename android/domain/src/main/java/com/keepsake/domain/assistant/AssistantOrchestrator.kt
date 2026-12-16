package com.keepsake.domain.assistant

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** Coordinates one assistant run: conversation state, retrieval, grounded answer and streaming events. */
class AssistantOrchestrator(
    private val conversations: ConversationManager,
    private val repository: AssistantRepository,
    private val understanding: QueryUnderstanding = QueryUnderstanding(),
    private val followUps: FollowUpResolver = FollowUpResolver(),
    private val contextBuilder: ConversationContextBuilder = ConversationContextBuilder(),
    private val planner: RetrievalPlanner = RetrievalPlanner(),
    private val retriever: HybridRetriever? = null,
    private val generator: AnswerGenerator = DeterministicAnswerGenerator(),
    private val validator: GroundedAnswerValidator = GroundedAnswerValidator(),
    private val policies: PolicyGuard? = null,
    private val telemetry: AssistantTelemetry = AssistantTelemetry(),
    private val clock: () -> Long = { System.currentTimeMillis() },
) {
    fun ask(accountId: String, conversationId: String?, question: String, clientMessageId: String): Flow<AssistantStreamEvent> = flow {
        val understood = understanding.understand(question)
        if (understood !is UnderstandingResult.Ready) {
            val message = (understood as? UnderstandingResult.TooLong)?.message ?: "Type a question first."
            emit(AssistantStreamEvent.Failed(null, "INVALID_QUESTION", message, false))
            return@flow
        }
        val conversation = conversations.ensure(accountId, conversationId, question)
        repository.messageByClientId(accountId, conversation.id, clientMessageId)?.let { existing ->
            if (existing.isComplete && existing.answer != null) {
                emit(AssistantStreamEvent.Completed(existing))
                return@flow
            }
        }
        val userId = "u:$clientMessageId"; val assistantId = "a:$clientMessageId"; val now = clock()
        repository.appendMessage(
            accountId,
            AssistantMessage(userId, conversation.id, MessageRole.USER, understood.query.raw, MessageStatus.COMPLETE, now, clientMessageId = clientMessageId),
        )
        val pending = AssistantMessage(assistantId, conversation.id, MessageRole.ASSISTANT, "Working...", MessageStatus.PENDING, now, clientMessageId = clientMessageId)
        repository.saveAnswer(accountId, pending)
        emit(AssistantStreamEvent.Started(assistantId, conversation.id, userId, assistantId))
    }
}
