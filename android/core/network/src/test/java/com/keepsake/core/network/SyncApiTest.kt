package com.keepsake.core.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import retrofit2.Retrofit

internal class SyncApiTest {

    private val server = MockWebServer()
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    private val api by lazy {
        server.start()
        Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(KeepsakeApi::class.java)
    }

    @AfterEach
    fun tearDown() = runCatching { server.shutdown() }.let { }

    @Test
    fun `pull sends the cursor and decodes a change page`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"changes":[{"sequence":7,"resourceType":"DOCUMENT","resourceId":"r1",
                   "resourceVersion":2,"changeType":"UPDATE","changedAt":"2026-01-01T00:00:00Z",
                   "deleted":false,"payload":{"title":"Lease"}}],"nextCursor":"next",
                   "hasMore":true,"latestSequence":7}""",
            ),
        )

        val page = api.pull("cursor-1", 25)

        assertEquals("/api/v1/sync/pull?cursor=cursor-1&limit=25", server.takeRequest().path)
        assertEquals(7, page.changes.single().sequence)
        assertEquals("next", page.nextCursor)
        assertTrue(page.hasMore)
    }

    @Test
    fun `push posts every operation with its base version`() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"outcomes":[{"operationId":"op-1","status":"ACCEPTED","resourceVersion":1}],
                   "serverTime":"2026-01-01T00:00:00Z"}""",
            ),
        )
        val body = SyncPushRequestDto(
            "device",
            operations = listOf(SyncOperationDto("op-1", "DOCUMENT", "r1", "UPSERT", 0)),
        )

        val response = api.push(body)
        val sent = server.takeRequest()

        assertEquals("POST", sent.method)
        assertEquals("ACCEPTED", response.outcomes.single().status)
        assertTrue(sent.body.readUtf8().contains("\"baseVersion\":0"))
    }
}
