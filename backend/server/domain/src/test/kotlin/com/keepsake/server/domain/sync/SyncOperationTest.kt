package com.keepsake.server.domain.sync

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncOperationTest {
    private val id = UUID.randomUUID()

    @Test
    fun `operation keeps its client identity and empty payload default`() {
        val operation = SyncOperation(
            operationId = "op-1",
            resourceType = SyncResourceType.DOCUMENT,
            resourceId = id,
            operationType = SyncOperationType.UPSERT,
            baseVersion = 3L,
            payloadVersion = 1,
        )
        assertEquals("op-1", operation.operationId)
        assertEquals(id, operation.resourceId)
        assertEquals(emptyMap<String, String?>(), operation.payload)
    }

    @Test
    fun `batch carries one device and protocol version`() {
        val batch = SyncPushBatch(UUID.randomUUID(), 1, emptyList())
        assertEquals(1, batch.protocolVersion)
        assertEquals(0, batch.operations.size)
    }
}
