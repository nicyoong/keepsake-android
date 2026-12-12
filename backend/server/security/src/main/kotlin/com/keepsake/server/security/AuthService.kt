package com.keepsake.server.security

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.UnauthorizedException
import com.keepsake.server.domain.account.AccountStatus
import com.keepsake.server.domain.account.RefreshToken
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.User
import com.keepsake.server.domain.account.UserRepository
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.util.Base64
import java.util.HexFormat
import java.util.Locale
import java.util.UUID
import org.springframework.security.crypto.password.PasswordEncoder

data class AuthResult(
    val accessToken: String,
    val refreshToken: String,
    val accessTokenExpiresAt: Instant,
    val refreshTokenExpiresAt: Instant,
    val user: User,
)

/**
 * Registration, login, rotation and revocation. Access tokens are JWTs with a short
 * life; refresh tokens are random opaque values stored only as a SHA-256 hash.
 */
class AuthService(
    private val users: UserRepository,
    private val refreshTokens: RefreshTokenRepository,
    private val passwordEncoder: PasswordEncoder,
    private val tokenIssuer: TokenIssuer,
    private val properties: SecurityProperties,
    private val clock: Clock,
) {

    private val random = SecureRandom()

    fun register(email: String, password: String, displayName: String): AuthResult {
        val cleanEmail = requireEmail(email)
