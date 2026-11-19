package com.keepsake.domain

import com.keepsake.domain.model.OutboxOperation
import kotlinx.coroutines.flow.Flow

/**
 * Local outbox for future opt-in synchronization. Local writes never wait on the network:
 * operations queue here until a sync worker drains them.
 */
interface SyncOutboxRepository {
    suspend fun enqueue(operation: OutboxOperation, payload: String?)
    fun observePending(): Flow<List<OutboxOperation>>

    /** Marks one attempt as failed so the worker can back off and retry later. */
    suspend fun markFailed(id: String, error: String, at: Long): Boolean

    /** Removes an operation the server accepted, so it never drains twice. */
    suspend fun complete(id: String)
}
