package com.keepsake.server.api.storage

import com.keepsake.server.api.userId
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.domain.storage.DownloadService
import com.keepsake.server.domain.storage.StoragePolicy
import com.keepsake.server.domain.storage.StorageRepository
import com.keepsake.server.domain.storage.StorageUsage
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Document storage")
class DownloadController(
    private val downloads: DownloadService,
    private val repository: StorageRepository,
    private val policy: StoragePolicy,
) {

    @PostMapping("/documents/{documentId}/downloads")
    fun create(
        authentication: Authentication,
        @PathVariable documentId: UUID,
        @Valid @RequestBody(required = false) request: CreateDownloadRequest?,
    ): ResponseEntity<DownloadTicketResponse> {
        val session = downloads.createSession(
            authentication.userId(), documentId, request?.versionId, request?.deviceId,
        )
        val plan = downloads.plan(authentication.userId(), session.id, null)
        return ResponseEntity.status(HttpStatus.CREATED).body(
            DownloadTicketResponse(
                session.id, session.documentId, session.versionId, session.expiresAt,
                plan.version.fileSize, plan.version.sha256, plan.version.mimeType,
                plan.version.originalFilename,
            ),
        )
    }

    @GetMapping("/downloads/{downloadId}")
    fun download(
        authentication: Authentication,
        @PathVariable downloadId: UUID,
        @RequestHeader(value = HttpHeaders.RANGE, required = false) range: String?,
        request: HttpServletRequest,
        response: HttpServletResponse,
    ) {
        val owner = authentication.userId()
        val plan = downloads.plan(owner, downloadId, range)
        response.status = if (plan.partial) HttpStatus.PARTIAL_CONTENT.value() else HttpStatus.OK.value()
        response.contentType = plan.version.mimeType
        response.setContentLengthLong(plan.contentLength)
        response.setHeader(HttpHeaders.ACCEPT_RANGES, "bytes")
        response.setHeader("X-Content-SHA256", plan.version.sha256)
        response.setHeader(HttpHeaders.ETAG, "\"${plan.version.sha256}\"")
        response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store")
        response.setHeader(
            HttpHeaders.CONTENT_DISPOSITION,
            "attachment; filename=\"${safeFilename(plan.version.originalFilename)}\"",
        )
        plan.range?.let {
            response.setHeader(HttpHeaders.CONTENT_RANGE, "bytes ${it.start}-${it.end}/${plan.version.fileSize}")
        }
        downloads.stream(plan, response.outputStream)
    }

    @GetMapping("/storage/usage")
    fun usage(authentication: Authentication): StorageUsageResponse {
        val owner = authentication.userId()
        val quota = repository.quota(owner, policy.maxQuotaBytes)
        return StorageUsageResponse.from(
            StorageUsage(quota.maxBytes, quota.usedBytes, quota.reservedBytes, quota.availableBytes),
        )
    }

    private fun safeFilename(name: String): String =
        name.replace("\"", "").replace("\\", "").replace("\r", "").replace("\n", "")

    companion object {
        val JSON: MediaType = MediaType.APPLICATION_JSON
    }
}
