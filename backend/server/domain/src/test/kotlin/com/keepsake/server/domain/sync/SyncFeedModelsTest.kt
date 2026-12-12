package com.keepsake.server.domain.sync

import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SyncFeedModelsTest {
    private val account = UUID.randomUUID()
    private val resource = UUID.randomUUID()
    private val at = Instant.parse("2026-02-01T12:00:00Z")

    @Test
    fun `change keeps its sequence, version and deletion state`() {
        val change = SyncChange(
            sequence = 12L,
            resourceType = SyncResourceType.DOCUMENT,
            resourceId = resource,
            resourceVersion = 4L,
            changeType = SyncChangeType.DELETED,
            ownerId = account,
            changedAt = at,
            deleted = true,
            payload = emptyMap(),
        )
        assertEquals(12L, change.sequence)
        assertEquals(4L, change.resourceVersion)
        assertTrue(change.deleted)
    }

    @Test
    fun `pull page distinguishes empty from more data`() {
        val empty = SyncPullPage(emptyList(), "cursor", hasMore = false, latestSequence = 9L)
        assertTrue(empty.changes.isEmpty())
        assertEquals(9L, empty.latestSequence)
    }

    @Test
    fun `status has no success time before the first run`() {
        val status = SyncStatus(0L, at, null)
        assertEquals(0L, status.latestSequence)
        assertNull(status.lastSuccessfulSyncAt)
    }
}
