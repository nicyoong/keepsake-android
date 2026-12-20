package com.keepsake.server.security

import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.OctetSequenceKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.keepsake.server.domain.account.AuthSessionRepository
import com.keepsake.server.domain.account.PasswordResetTokenRepository
import com.keepsake.server.domain.account.RefreshTokenRepository
import com.keepsake.server.domain.account.UserRepository
import com.keepsake.server.domain.security.AuditTrail
import java.time.Clock
import java.time.Duration
import javax.crypto.SecretKey
import javax.crypto.spec.SecretKeySpec
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.oauth2.jose.jws.MacAlgorithm
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.core.OAuth2TokenValidator
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtEncoder
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

/**
 * Stateless JWT security. Only the health and authentication entry points are public;
 * every other route needs a valid access token. API documentation also needs a token and
 * is disabled in the production profile by springdoc configuration.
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
        val (keyId, secret) = properties.jwtKeys().first()
        val jwk = OctetSequenceKey.Builder(secretKey(secret)).keyID(keyId).build()
        return NimbusJwtEncoder(ImmutableJWKSet(JWKSet(jwk)))
    }

    @Bean
    fun jwtDecoder(properties: SecurityProperties): JwtDecoder =
        RotatingJwtDecoder(properties.jwtKeys().map { (_, secret) -> decoderFor(secret, properties) })

    private fun decoderFor(secret: String, properties: SecurityProperties): JwtDecoder {
        val decoder = NimbusJwtDecoder.withSecretKey(secretKey(secret))
            .macAlgorithm(MacAlgorithm.HS256)
            .build()
        val audienceValidator = OAuth2TokenValidator<Jwt> { jwt ->
            if (jwt.audience?.contains(properties.audience) == true) {
                OAuth2TokenValidatorResult.success()
            } else {
                OAuth2TokenValidatorResult.failure(
                    OAuth2Error("invalid_token", "The required audience is missing", null),
                )
            }
        }
        decoder.setJwtValidator(
            DelegatingOAuth2TokenValidator(JwtValidators.createDefaultWithIssuer(properties.issuer), audienceValidator),
        )
        return decoder
    }

    @Bean
    fun tokenIssuer(encoder: JwtEncoder, properties: SecurityProperties, clock: Clock): TokenIssuer =
        JwtTokenIssuer(encoder, properties, clock)

    @Bean
    fun authService(
        users: UserRepository,
        refreshTokens: RefreshTokenRepository,
        sessions: AuthSessionRepository,
        passwordEncoder: PasswordEncoder,
        tokenIssuer: TokenIssuer,
        properties: SecurityProperties,
        clock: Clock,
        audit: AuditTrail,
    ): AuthService = AuthService(users, refreshTokens, sessions, passwordEncoder, tokenIssuer, properties, clock, audit)

    @Bean
    fun passwordResetNotifier(properties: SecurityProperties): PasswordResetNotifier =
        OutboxPasswordResetNotifier(java.nio.file.Path.of(properties.passwordResetOutbox))

    @Bean
    fun passwordResetService(
        users: UserRepository,
        tokens: PasswordResetTokenRepository,
        sessions: AuthSessionRepository,
        refreshTokens: RefreshTokenRepository,
        passwordEncoder: PasswordEncoder,
        clock: Clock,
        notifier: PasswordResetNotifier,
        audit: AuditTrail,
    ): PasswordResetService = PasswordResetService(users, tokens, sessions, refreshTokens, passwordEncoder, clock, notifier, audit)

    @Bean
    fun authRateLimiter(properties: SecurityProperties, jdbc: JdbcTemplate, clock: Clock): RateLimiter =
        JdbcRateLimiter(jdbc, properties.maxAuthAttemptsPerMinute, Duration.ofMinutes(1), clock)

    @Bean
    fun apiRateLimiter(properties: SecurityProperties, jdbc: JdbcTemplate, clock: Clock): RateLimiter =
        JdbcRateLimiter(jdbc, properties.maxApiRequestsPerMinute, Duration.ofMinutes(1), clock)

    @Bean
    fun apiQuotaFilter(@Qualifier("apiRateLimiter") limiter: RateLimiter, writer: SecurityErrorWriter): ApiQuotaFilter =
        ApiQuotaFilter(limiter, writer)

    @Bean
    fun correlationIdFilter(): CorrelationIdFilter = CorrelationIdFilter()

    @Bean
    fun authRateLimitFilter(@Qualifier("authRateLimiter") limiter: RateLimiter, writer: SecurityErrorWriter): AuthRateLimitFilter =
        AuthRateLimitFilter(limiter, writer)

    @Bean
    fun requestSizeLimitFilter(properties: SecurityProperties, writer: SecurityErrorWriter): RequestSizeLimitFilter =
        RequestSizeLimitFilter(properties.maxJsonRequestBytes, writer)

    @Bean
    fun sessionGuardFilter(
        sessions: AuthSessionRepository,
        users: UserRepository,
        writer: SecurityErrorWriter,
        clock: Clock,
    ): SessionGuardFilter = SessionGuardFilter(sessions, users, writer, clock)

    @Bean
    fun securityFilterChain(
        http: HttpSecurity,
        properties: SecurityProperties,
        writer: SecurityErrorWriter,
        correlationIdFilter: CorrelationIdFilter,
        rateLimitFilter: AuthRateLimitFilter,
        sizeLimitFilter: RequestSizeLimitFilter,
        sessionGuardFilter: SessionGuardFilter,
        apiQuotaFilter: ApiQuotaFilter,
    ): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .headers { headers ->
                headers
                    .contentTypeOptions { }
                    .frameOptions { it.deny() }
                    .httpStrictTransportSecurity { it.includeSubDomains(true).maxAgeInSeconds(31536000) }
                    .referrerPolicy { it.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER) }
                    .contentSecurityPolicy { it.policyDirectives("default-src 'none'; frame-ancestors 'none'") }
                    .permissionsPolicy { it.policy("camera=(), microphone=(), geolocation=()") }
            }
            .cors { it.configurationSource(corsConfigurationSource(properties)) }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    .requestMatchers(
                        HttpMethod.POST,
                        "/api/v1/auth/register",
                        "/api/v1/auth/login",
                        "/api/v1/auth/refresh",
                        "/api/v1/auth/logout",
                        "/api/v1/auth/password-reset/request",
                        "/api/v1/auth/password-reset/confirm",
                    ).permitAll()
                    .requestMatchers(
                        "/api/v1/health",
                        "/api/v1/health/live",
                        "/api/v1/health/ready",
                        "/actuator/health",
                        "/actuator/info",
                    )
                    .permitAll()
                    .anyRequest()
                    .authenticated()
            }
            .oauth2ResourceServer { oauth ->
                oauth.jwt { it.decoder(jwtDecoder(properties)) }
                oauth.authenticationEntryPoint { _, response, _ ->
                    writer.write(response, 401, "UNAUTHORIZED", "Authentication is required")
                }
            }
            .exceptionHandling { ex ->
                ex.authenticationEntryPoint { _, response, _ ->
                    writer.write(response, 401, "UNAUTHORIZED", "Authentication is required")
                }
                ex.accessDeniedHandler { _, response, _ ->
                    writer.write(response, 403, "FORBIDDEN", "Access is denied")
                }
            }
            .addFilterBefore(correlationIdFilter, BearerTokenAuthenticationFilter::class.java)
            .addFilterAfter(rateLimitFilter, CorrelationIdFilter::class.java)
            .addFilterAfter(sizeLimitFilter, AuthRateLimitFilter::class.java)
            .addFilterAfter(sessionGuardFilter, BearerTokenAuthenticationFilter::class.java)
            .addFilterAfter(apiQuotaFilter, SessionGuardFilter::class.java)
        return http.build()
    }

    private fun secretKey(secret: String): SecretKey =
        SecretKeySpec(secret.toByteArray(), "HmacSHA256")

    private fun corsConfigurationSource(properties: SecurityProperties): CorsConfigurationSource {
        val config = CorsConfiguration()
        config.allowedOrigins = properties.allowedOrigins
        config.allowedMethods = listOf("GET", "POST", "PATCH", "DELETE", "OPTIONS")
        config.allowedHeaders = listOf("Authorization", "Content-Type", CorrelationIdFilter.HEADER)
        config.exposedHeaders = listOf(CorrelationIdFilter.HEADER)
        config.maxAge = 3600
        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/api/**", config)
        return source
    }
}
