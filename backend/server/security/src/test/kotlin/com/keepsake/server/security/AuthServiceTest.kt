package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.UnauthorizedException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.RefreshToken
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.User
import com.keepsake.server.domain.account.UserRepository
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder

class AuthServiceTest {

