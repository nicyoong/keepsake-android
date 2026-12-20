package com.keepsake.server.api.auth

import com.keepsake.server.security.PasswordResetService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/auth/password-reset")
@Tag(name = "Authentication")
class PasswordResetController(private val resets: PasswordResetService) {

    @PostMapping("/request")
    fun request(@Valid @RequestBody request: PasswordResetRequest): ResponseEntity<Void> {
        resets.request(request.email)
        return ResponseEntity.status(HttpStatus.ACCEPTED).build()
    }

    @PostMapping("/confirm")
    fun confirm(@Valid @RequestBody request: PasswordResetConfirmRequest): ResponseEntity<Void> {
        resets.reset(request.token, request.newPassword)
        return ResponseEntity.noContent().build()
    }
}
