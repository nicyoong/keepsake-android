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
import retrofit2.http.GET

class ApiCallerTest {

    private interface TestApi {
        @GET("ok")
        suspend fun ok(): AccountDto
    }

    private val server = MockWebServer()
    private val json = Json { ignoreUnknownKeys = true }
    private val caller = ApiCaller(json)

    private fun api(): TestApi {
        server.start()
        return Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TestApi::class.java)
    }

    @AfterEach
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun successfulResponseIsMappedToSuccess() = runTest {
        server.enqueue(
            MockResponse().setBody(
                """{"id":"u1","email":"ada@example.com","displayName":"Ada","status":"ACTIVE",
                   "createdAt":"2026-01-01T10:00:00Z","updatedAt":"2026-01-01T10:00:00Z"}"""
            )
        )
        val result = caller.call { api().ok() }
        assertTrue(result is ApiResult.Success)
        assertEquals("ada@example.com", (result as ApiResult.Success).value.email)
    }

    @Test
    fun unauthorizedResponseCarriesTheServerCode() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"code":"UNAUTHORIZED","message":"Authentication is required","status":401,
                   "correlationId":"req-1"}"""
            )
        )
        val result = caller.call { api().ok() }
        assertTrue(result is ApiResult.HttpError)
        result as ApiResult.HttpError
        assertEquals(401, result.status)
        assertEquals("UNAUTHORIZED", result.code)
        assertEquals("req-1", result.correlationId)
    }

    @Test
    fun unreadableErrorBodyStillProducesAStableCode() = runTest {
        server.enqueue(MockResponse().setResponseCode(500).setBody("<html>broken</html>"))
        val result = caller.call { api().ok() }
        assertTrue(result is ApiResult.HttpError)
        assertEquals("HTTP_500", (result as ApiResult.HttpError).code)
    }

    @Test
    fun anUnreachableServerBecomesAConnectionError() = runTest {
        server.start()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(TestApi::class.java)
        server.shutdown()
        val result = caller.call { api.ok() }
        assertTrue(result is ApiResult.ConnectionError)
        assertEquals("offline", (result as ApiResult.ConnectionError).reason)
    }
}
