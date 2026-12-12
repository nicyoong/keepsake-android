package com.keepsake.server.api.storage

import com.keepsake.server.api.userId
import com.keepsake.server.common.BadRequestException
import com.keepsake.server.domain.storage.CreateUploadCommand
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.UploadService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Document storage")
class UploadController(
    private val uploads: UploadService,
    private val repository: StorageRepository,
    private val policy: StoragePolicy,
) {

    @PostMapping("/documents/{documentId}/uploads")
    fun create(
        authentication: Authentication,
        @PathVariable documentId: UUID,
        @Valid @RequestBody request: CreateUploadRequest,
    ): ResponseEntity<UploadSessionResponse> {
        val view = uploads.createSession(
            authentication.userId(), documentId,
            CreateUploadCommand(
                request.deviceId, request.expectedSize, request.sha256,
                request.mimeType, request.originalFilename,
