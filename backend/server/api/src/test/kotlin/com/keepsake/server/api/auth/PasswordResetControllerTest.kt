package com.keepsake.server.api.auth

import com.keepsake.server.api.TestMvc
import com.keepsake.server.security.PasswordResetService
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class PasswordResetControllerTest {
    private val resets = mockk<PasswordResetService>(relaxed = true)
    private lateinit var mvc: MockMvc

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(PasswordResetController(resets))
    }

    @Test
    fun requestAlwaysAcceptsAValidEmail() {
        mvc.perform(
            post("/api/v1/auth/password-reset/request")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"ada@example.com"}""")
        ).andExpect(status().isAccepted)
        verify { resets.request("ada@example.com") }
    }

    @Test
    fun confirmReturnsNoContentAndValidatesTheBody() {
        val token = "t".repeat(43)
        mvc.perform(
            post("/api/v1/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"token":"$token","newPassword":"new password 123"}""")
        ).andExpect(status().isNoContent)
        verify { resets.reset(token, "new password 123") }
        mvc.perform(
            post("/api/v1/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"token":"short","newPassword":"short"}""")
        ).andExpect(status().isBadRequest)
    }
}
