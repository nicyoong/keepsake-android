package com.keepsake.server.api.sync

import com.keepsake.server.api.userId
import com.keepsake.server.domain.sync.SyncService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/sync")
@Tag(name = "Sync")
class SyncController(private val sync: SyncService) {

    @PostMapping("/push")
    fun push(
        authentication: Authentication,
        @Valid @RequestBody request: SyncPushRequest,
    ): SyncPushResponse = sync.push(authentication.userId(), request.toDomain()).toResponse()

    @GetMapping("/pull")
    fun pull(
        authentication: Authentication,
        @RequestParam(required = false) cursor: String?,
        @RequestParam(defaultValue = "50") limit: Int,
    ): SyncPullResponse = sync.pull(authentication.userId(), cursor.orEmpty(), limit).toResponse()

    @GetMapping("/status")
    fun status(authentication: Authentication): SyncStatusResponse =
        sync.status(authentication.userId()).toResponse()
}
