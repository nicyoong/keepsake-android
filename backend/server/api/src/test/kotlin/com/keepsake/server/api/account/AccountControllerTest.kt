package com.keepsake.server.api.account

import com.keepsake.server.api.TestMvc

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
