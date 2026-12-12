package com.keepsake.core.network

import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class AuthInterceptorTest {

    private val server = MockWebServer()

    @AfterEach
    fun tearDown() {
        server.shutdown()
    }

    private fun callWith(store: TokenStore): okhttp3.Response {
        server.enqueue(MockResponse().setBody("{}"))
        val client = OkHttpClient.Builder().addInterceptor(AuthInterceptor(store)).build()
        val request = Request.Builder().url(server.url("/api/v1/account")).build()
        return client.newCall(request).execute()
    }

    @Test
    fun addsTheBearerTokenWhenOneIsStored() {
        val store = InMemoryTokenStore()
        store.update("access-token", "refresh-token")
        callWith(store).use { response ->
            assertEquals(200, response.code)
        }
        assertEquals("Bearer access-token", server.takeRequest().getHeader("Authorization"))
    }

    @Test
    fun sendsNoAuthorizationHeaderWithoutAToken() {
        callWith(InMemoryTokenStore()).use { response ->
            assertEquals(200, response.code)
        }
        assertNull(server.takeRequest().getHeader("Authorization"))
    }
}
