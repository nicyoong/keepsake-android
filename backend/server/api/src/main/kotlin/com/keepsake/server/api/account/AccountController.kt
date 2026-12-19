package com.keepsake.server.api.account

import com.keepsake.server.api.auth.AccountResponse
import com.keepsake.server.api.userId
import com.keepsake.server.domain.account.AccountDeletionService
import com.keepsake.server.domain.account.AccountExportService
import com.keepsake.server.domain.account.AccountService
import com.keepsake.server.security.CorrelationIdFilter
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.slf4j.MDC
import org.springframework.http.CacheControl
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

data class UpdateAccountRequest(
    @field:NotBlank @field:Size(max = 120) val displayName: String,
)

@RestController
@RequestMapping("/api/v1/account")
@Tag(name = "Account")
class AccountController(
    private val accounts: AccountService,
    private val exports: AccountExportService,
    private val deletions: AccountDeletionService,
) {

    @GetMapping
    fun profile(authentication: Authentication): AccountResponse =
        AccountResponse.from(accounts.profile(authentication.userId()))

    @PatchMapping
    fun update(
        authentication: Authentication,
        @Valid @RequestBody request: UpdateAccountRequest,
    ): AccountResponse =
        AccountResponse.from(accounts.updateProfile(authentication.userId(), request.displayName))

    @PostMapping("/deactivate")
    fun deactivate(authentication: Authentication): AccountResponse =
        AccountResponse.from(accounts.deactivate(authentication.userId()))

    @DeleteMapping
    fun delete(authentication: Authentication): ResponseEntity<Void> {
        deletions.delete(authentication.userId(), correlationId = MDC.get(CorrelationIdFilter.MDC_KEY))
        return ResponseEntity.noContent().build()
    }

    @GetMapping("/export")
    fun export(authentication: Authentication): ResponseEntity<Map<String, Any?>> {
        val userId = authentication.userId()
        val export = exports.export(userId, correlationId = MDC.get(CorrelationIdFilter.MDC_KEY))
        val body = linkedMapOf<String, Any?>(
            "format" to "keepsake-export-v1",
            "exportedAt" to export.exportedAt,
            "account" to AccountResponse.from(export.account),
            "documents" to export.documents,
            "entities" to export.entities,
            "events" to export.events,
            "relationships" to export.relationships,
        )
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body)
    }
}
