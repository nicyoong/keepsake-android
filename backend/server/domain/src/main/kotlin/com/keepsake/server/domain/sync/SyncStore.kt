package com.keepsake.server.domain.sync

import java.time.Instant
import java.util.UUID

/** The current server state of one synchronized record. */
data class ResourceSnapshot(
    val resourceType: SyncResourceType,
    val resourceId: UUID,
    val version: Long,
    val deleted: Boolean,
    val payload: Map<String, String?>,
)

/**
 * The persistence seam for the sync engine. Every method is scoped by the owner. The
 * implementation must compare versions atomically, so two requests cannot both win.
 */
interface SyncStore {
    fun find(ownerId: UUID, type: SyncResourceType, id: UUID): ResourceSnapshot?

    /** Returns null when a row with this id already exists. */
    fun create(ownerId: UUID, type: SyncResourceType, id: UUID, payload: Map<String, String?>, now: Instant): ResourceSnapshot?

    /** Returns null when the version no longer matches. */
    fun update(
        ownerId: UUID,
        type: SyncResourceType,
        id: UUID,
        expectedVersion: Long,
        payload: Map<String, String?>,
        now: Instant,
    ): ResourceSnapshot?

    /** Returns null when the version no longer matches. A second delete is a no-op. */
    fun delete(
        ownerId: UUID,
        type: SyncResourceType,
        id: UUID,
        expectedVersion: Long,
        now: Instant,
    ): ResourceSnapshot?

    fun dependencyExists(ownerId: UUID, type: SyncResourceType, id: UUID): Boolean

    fun processed(ownerId: UUID, operationId: String): SyncOutcome?

    fun recordProcessed(ownerId: UUID, operationId: String, outcome: SyncOutcome, now: Instant)

    fun appendChange(ownerId: UUID, snapshot: ResourceSnapshot, changeType: SyncChangeType, now: Instant)

    /** Ordered by sequence, strictly greater than [afterSequence]. */
    fun changes(ownerId: UUID, afterSequence: Long, limit: Int): List<SyncChange>

    fun latestSequence(ownerId: UUID): Long

    fun lastSuccessfulSync(ownerId: UUID): Instant?
}

/** Runs one operation and its idempotency record in one transaction. */
interface SyncTransactions {
    fun <T> run(block: () -> T): T
}
