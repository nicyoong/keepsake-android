package com.keepsake.server.api.auth

import com.keepsake.server.api.TestMvc

import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.UnauthorizedException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import com.keepsake.server.security.AuthResult
import com.keepsake.server.security.AuthService
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class AuthControllerTest {

    private val auth = mockk<AuthService>()
    private lateinit var mvc: MockMvc
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val user = User(
        id = UUID.randomUUID(),
        email = "ada@example.com",
        normalizedEmail = "ada@example.com",
        passwordHash = "secret-hash",
        displayName = "Ada",
        status = AccountStatus.ACTIVE,
        createdAt = now,
        updatedAt = now,
    )
    private val result = AuthResult("access-token", "refresh-token", now.plusSeconds(900), now.plusSeconds(3600), user)

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(AuthController(auth))
    }

    @Test
    fun registerReturnsCreatedAndNeverThePasswordHash() {
        every { auth.register(any(), any(), any(), any()) } returns result
        mvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"ada@example.com","password":"correct horse 42","displayName":"Ada"}""")
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.accessToken").value("access-token"))
            .andExpect(jsonPath("$.tokenType").value("Bearer"))
            .andExpect(jsonPath("$.user.email").value("ada@example.com"))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
    }

    @Test
    fun duplicateEmailReturnsConflictWithACode() {
        every { auth.register(any(), any(), any(), any()) } throws
            ConflictException("EMAIL_ALREADY_REGISTERED", "An account with this email already exists")
        mvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"ada@example.com","password":"correct horse 42","displayName":"Ada"}""")
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"))
    }

    @Test
    fun validationFailureListsTheField() {
        mvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"none","password":"short","displayName":""}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
            .andExpect(jsonPath("$.fieldErrors").isArray)
    }

    @Test
    fun badCredentialsReturnUnauthorized() {
        every { auth.login(any(), any(), any()) } throws
            UnauthorizedException("AUTH_INVALID_CREDENTIALS", "Email or password is incorrect")
        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"ada@example.com","password":"wrong password"}""")
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"))
    }

    @Test
    fun logoutRevokesTheTokenAndReturnsNoContent() {
        every { auth.logout(any()) } returns Unit
        mvc.perform(
            post("/api/v1/auth/logout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"refreshToken":"refresh-token"}""")
        ).andExpect(status().isNoContent)
        verify { auth.logout("refresh-token") }
    }

    @Test
    fun malformedJsonIsRejectedWithoutAnInternalMessage() {
        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not json")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.code").value("MALFORMED_REQUEST"))
    }
}
