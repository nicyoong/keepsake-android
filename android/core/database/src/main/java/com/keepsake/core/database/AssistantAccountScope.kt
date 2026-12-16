package com.keepsake.core.database

/** Resolves the active local account from sync state and isolates every assistant read. */
class AssistantAccountScope(private val syncStateDao: SyncStateDao) {
    suspend fun activeAccountId(): String =
        syncStateDao.get()?.accountId?.trim()?.takeIf { it.isNotEmpty() } ?: LOCAL_ACCOUNT

    suspend fun allows(accountId: String): Boolean = accountId.isNotBlank() && accountId == activeAccountId()

    companion object {
        const val LOCAL_ACCOUNT = "local"
    }
}
