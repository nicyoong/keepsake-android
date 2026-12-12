package com.keepsake.core.network

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Test

internal class SyncDtosTest {
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }

    @Test
    fun `a push envelope keeps operation versions and payload`() {
        val request = SyncPushRequestDto(
            deviceId = "device",
            operations = listOf(
                SyncOperationDto(
                    operationId = "op-1",
                    resourceType = "DOCUMENT",
                    resourceId = "resource",
                    operationType = "UPSERT",
                    baseVersion = 2,
                    payload = mapOf("title" to "Lease"),
                ),
            ),
        )

        val encoded = json.encodeToString(SyncPushRequestDto.serializer(), request)
        val decoded = json.decodeFromString(SyncPushRequestDto.serializer(), encoded)

        assertEquals(1, decoded.protocolVersion)
        assertEquals(2, decoded.operations.single().baseVersion)
        assertEquals("Lease", decoded.operations.single().payload["title"])
    }

    @Test
    fun `a conflict outcome keeps both payloads`() {
        val response = json.decodeFromString(
            SyncPushResponseDto.serializer(),
            """{"outcomes":[{"operationId":"op-1","status":"CONFLICT","conflict":{
                "resourceType":"DOCUMENT","resourceId":"r1","baseVersion":1,"serverVersion":2,
                "serverPayload":{"title":"Server"},"clientPayload":{"title":"Local"},
                "changedFields":["title"],"deleted":false}}],"serverTime":"2026-01-01T00:00:00Z"}""",
        )

        val conflict = response.outcomes.single().conflict!!
        assertEquals("Server", conflict.serverPayload["title"])
        assertEquals("Local", conflict.clientPayload["title"])
        assertFalse(conflict.deleted)
    }
}
