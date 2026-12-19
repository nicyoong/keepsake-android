package com.keepsake.server.api.account

import com.keepsake.server.api.userId
import com.keepsake.server.domain.security.SecurityAuditEvent
import com.keepsake.server.domain.security.SecurityAuditRepository
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/account")
@Tag(name = "Account")
class AuditExportController(private val audit: SecurityAuditRepository) {

    @GetMapping("/audit")
    fun export(authentication: Authentication): ResponseEntity<Map<String, Any?>> {
        val userId = authentication.userId()
        val events = audit.findByAccount(userId, LIMIT)
        audit.append(
            SecurityAuditEvent(
                accountId = userId, actorId = userId, action = "AUDIT_EXPORTED",
                resourceType = "ACCOUNT", resourceId = userId.toString(),
            ),
        )
        val body = linkedMapOf<String, Any?>("format" to "keepsake-audit-v1", "events" to events)
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body)
    }

    companion object {
        const val LIMIT = 100
    }
}
