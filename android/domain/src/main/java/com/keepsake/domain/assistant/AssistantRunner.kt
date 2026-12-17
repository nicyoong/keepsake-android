package com.keepsake.domain.assistant

import kotlinx.coroutines.flow.Flow

/** Narrow interface for running and cancelling one assistant turn. */
interface AssistantRunner {
    fun ask(accountId: String, conversationId: String?, question: String, clientMessageId: String): Flow<AssistantStreamEvent>
    fun cancel(assistantMessageId: String)
}
