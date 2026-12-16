package com.keepsake.domain.assistant

/** Supplies the active local account id to assistant use cases and view models. */
interface AssistantAccountProvider {
    suspend fun activeAccountId(): String
}
