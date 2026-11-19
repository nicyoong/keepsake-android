package com.keepsake.domain

import com.keepsake.domain.model.OutboxOperation

/**
 * Local outbox for future opt-in synchronization. Local writes never wait on the network:
 * operations queue here until a sync worker drains them.
 */
interface SyncOutboxRepository {
    suspend fun enqueue(operation: OutboxOperation, payload: String?)
}
