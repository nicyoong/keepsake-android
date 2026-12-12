package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class SyncBatchValidatorTest {
    private val device = UUID.randomUUID()
    private val resource = UUID.randomUUID()

    private fun operation(
        type: SyncOperationType = SyncOperationType.UPSERT,
        base: Long = 0,
        payload: Map<String, String?> = mapOf("title" to "Lease"),
    ) = SyncOperation("op-1", SyncResourceType.DOCUMENT, resource, type, base, 1, payload)

    @Test
    fun `an empty or oversized batch is rejected`() {
        assertThrows(BadRequestException::class.java) {
            SyncBatchValidator.validate(SyncPushBatch(device, 1, emptyList()))
        }
        val many = List(101) { operation().copy(operationId = "op-$it") }
        assertThrows(BadRequestException::class.java) {
            SyncBatchValidator.validate(SyncPushBatch(device, 1, many))
        }
    }

    @Test
    fun `an unsupported protocol is rejected`() {
        assertThrows(BadRequestException::class.java) {
            SyncBatchValidator.validate(SyncPushBatch(device, 2, listOf(operation())))
        }
    }

    @Test
    fun `an operation envelope is checked`() {
        assertNull(SyncBatchValidator.validate(operation()))
        assertEquals("baseVersion is required", SyncBatchValidator.validate(operation(type = SyncOperationType.DELETE, base = 0)))
        assertEquals("payloadVersion is not supported", SyncBatchValidator.validate(operation().copy(payloadVersion = 2)))
        assertEquals("operationId is required", SyncBatchValidator.validate(operation().copy(operationId = " ")))
        assertEquals(
            "a payload value is too long",
            SyncBatchValidator.validate(operation(payload = mapOf("title" to "x".repeat(4001)))),
        )
    }
}
