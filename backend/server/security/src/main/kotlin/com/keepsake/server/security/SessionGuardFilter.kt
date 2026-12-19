package com.keepsake.server.security

import com.keepsake.server.domain.account.AuthSessionRepository
import com.keepsake.server.domain.account.UserRepository
import jakarta.servlet.FilterChain
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import java.time.Clock
import java.time.Instant
import java.util.UUID
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.filter.OncePerRequestFilter

/** Rejects a valid access token when its session or account is no longer active. */
class SessionGuardFilter(
    private val sessions: AuthSessionRepository,
    private val users: UserRepository,
    private val errorWriter: SecurityErrorWriter,
    private val clock: Clock,
) : OncePerRequestFilter() {
    override fun doFilterInternal(request: HttpServletRequest, response: HttpServletResponse, chain: FilterChain) {
        val auth = SecurityContextHolder.getContext().authentication
        if (auth is JwtAuthenticationToken) {
            val sid = auth.token.getClaimAsString("sid")?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            val userId = auth.token.subject?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            val session = sid?.let(sessions::findById)
            val user = userId?.let(users::findById)
            val valid = session != null && session.userId == userId && session.isActive(Instant.now(clock)) && user?.isActive == true
            if (!valid) {
                SecurityContextHolder.clearContext()
                errorWriter.write(response, 401, "UNAUTHORIZED", "The session is no longer valid")
                return
            }
        }
        chain.doFilter(request, response)
    }
}
