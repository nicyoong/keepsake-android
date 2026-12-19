package com.keepsake.server.api.account

import com.keepsake.server.api.TestMvc

import com.keepsake.server.domain.account.AccountDeletionService
import com.keepsake.server.domain.account.AccountExportService
import com.keepsake.server.domain.account.AccountService
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.User
import io.mockk.every
import io.mockk.mockk
import java.time.Instant
import java.util.UUID
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

class AccountControllerTest {

    private val accounts = mockk<AccountService>()
    private val exports = mockk<AccountExportService>(relaxed = true)
    private val deletions = mockk<AccountDeletionService>(relaxed = true)
    private lateinit var mvc: MockMvc
    private val now = Instant.parse("2026-01-01T10:00:00Z")
    private val user = User(
        id = UUID.randomUUID(),
        email = "ada@example.com",
        normalizedEmail = "ada@example.com",
        passwordHash = "hash",
        displayName = "Ada",
        status = AccountStatus.ACTIVE,
        createdAt = now,
        updatedAt = now,
    )

    @BeforeEach
    fun setUp() {
        mvc = TestMvc.build(AccountController(accounts, exports, deletions))
    }

    private fun principal() = UsernamePasswordAuthenticationToken(user.id.toString(), null)

    @Test
    fun profileReturnsOnlyTheTokenOwner() {
        every { accounts.profile(user.id) } returns user
        mvc.perform(get("/api/v1/account").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.email").value("ada@example.com"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist())
    }

    @Test
    fun updateUsesTheTokenOwnerNotARequestedId() {
        every { accounts.updateProfile(user.id, "Ada Lovelace", any()) } returns user.copy(displayName = "Ada Lovelace")
        mvc.perform(
            patch("/api/v1/account")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"displayName":"Ada Lovelace"}""")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.displayName").value("Ada Lovelace"))
    }

    @Test
    fun blankDisplayNameIsRejected() {
        mvc.perform(
            patch("/api/v1/account")
                .principal(principal())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"displayName":" "}""")
        ).andExpect(status().isBadRequest)
    }

    @Test
    fun deactivateReturnsTheDeactivatedAccount() {
        every { accounts.deactivate(user.id, any()) } returns user.copy(status = AccountStatus.DEACTIVATED)
        mvc.perform(post("/api/v1/account/deactivate").principal(principal()))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("DEACTIVATED"))
    }
}
