package com.keepsake.server.api.sync

import com.keepsake.server.domain.sync.SyncOperationType
import com.keepsake.server.domain.sync.SyncResourceType
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SyncRequestDtosTest {

    @Test
    fun `a push request maps to the domain batch`() {
        val device = UUID.randomUUID()
        val resource = UUID.randomUUID()
        val request = SyncPushRequest(
            device,
            1,
            listOf(
                SyncOperationRequest(
                    "op-1", SyncResourceType.DOCUMENT, resource,
                    SyncOperationType.UPSERT, 0L, 1, mapOf("title" to "Lease"),
                ),
            ),
        )
        val batch = request.toDomain()
        assertEquals(device, batch.deviceId)
        assertEquals("op-1", batch.operations.single().operationId)
        assertEquals("Lease", batch.operations.single().payload["title"])
    }
}
