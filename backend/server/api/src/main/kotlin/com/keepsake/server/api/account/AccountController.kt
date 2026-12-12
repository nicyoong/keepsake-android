package com.keepsake.server.api.account

import com.keepsake.server.api.auth.AccountResponse
import com.keepsake.server.api.userId
import com.keepsake.server.domain.account.AccountService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import org.springframework.security.core.Authentication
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
class AccountController(private val accounts: AccountService) {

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
}
