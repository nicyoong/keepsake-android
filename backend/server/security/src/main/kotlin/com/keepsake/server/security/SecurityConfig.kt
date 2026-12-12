package com.keepsake.server.security

import com.nimbusds.jose.jwk.source.ImmutableSecret
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.UserRepository
import java.time.Clock
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

/**
 * Stateless JWT security. Only the health and authentication entry points are public;
 * every other route needs a valid access token. Swagger is disabled in the production
 * profile by springdoc configuration.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
@EnableConfigurationProperties(SecurityProperties::class)
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()

    @Bean
    fun clock(): Clock = Clock.systemUTC()

    @Bean
    fun jwtEncoder(properties: SecurityProperties): JwtEncoder {
        properties.requireValidSecret()
        val secret = secretKey(properties)
        return NimbusJwtEncoder(ImmutableSecret(secret))
    }

    @Bean
    fun jwtDecoder(properties: SecurityProperties): JwtDecoder {
        properties.requireValidSecret()
        val decoder = NimbusJwtDecoder.withSecretKey(secretKey(properties))
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer))
        return decoder
    }

    @Bean
    fun tokenIssuer(encoder: JwtEncoder, properties: SecurityProperties, clock: Clock): TokenIssuer =
        JwtTokenIssuer(encoder, properties, clock)

    @Bean
    fun authService(
        users: UserRepository,
        refreshTokens: RefreshTokenRepository,
        passwordEncoder: PasswordEncoder,
        tokenIssuer: TokenIssuer,
        properties: SecurityProperties,
        clock: Clock,
    ): AuthService = AuthService(users, refreshTokens, passwordEncoder, tokenIssuer, properties, clock)

    @Bean
    fun authRateLimiter(properties: SecurityProperties): AuthRateLimiter =
        AuthRateLimiter(properties.maxAuthAttemptsPerMinute)

    @Bean
    fun correlationIdFilter(): CorrelationIdFilter = CorrelationIdFilter()

    @Bean
    fun authRateLimitFilter(limiter: AuthRateLimiter, writer: SecurityErrorWriter): AuthRateLimitFilter =
        AuthRateLimitFilter(limiter, writer)

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
