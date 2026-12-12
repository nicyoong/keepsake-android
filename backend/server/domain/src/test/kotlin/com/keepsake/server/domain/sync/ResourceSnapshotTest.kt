package com.keepsake.server.domain.sync

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ResourceSnapshotTest {

    @Test
    fun `snapshot keeps a stable id and version`() {
        val id = UUID.randomUUID()
        val snapshot = ResourceSnapshot(SyncResourceType.ENTITY, id, 3L, false, mapOf("name" to "Acme"))
        assertTrue(snapshot.resourceId == id)
        assertTrue(snapshot.version == 3L)
        assertFalse(snapshot.deleted)
    }
}
