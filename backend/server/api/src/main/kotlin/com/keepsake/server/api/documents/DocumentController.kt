package com.keepsake.server.api.documents

import com.keepsake.server.api.PageResponse
import com.keepsake.server.api.userId
import com.keepsake.server.domain.documents.DocumentService
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import java.util.UUID
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/documents")
@Tag(name = "Documents")
class DocumentController(private val documents: DocumentService) {

    @PostMapping
    fun create(
        authentication: Authentication,
        @Valid @RequestBody request: CreateDocumentRequest,
    ): ResponseEntity<DocumentResponse> {
        val created = documents.create(authentication.userId(), request.toCommand())
        return ResponseEntity.status(HttpStatus.CREATED).body(DocumentResponse.from(created))
    }

    @GetMapping
    fun list(
        authentication: Authentication,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<DocumentResponse> =
        PageResponse.from(documents.list(authentication.userId(), page, size), DocumentResponse::from)

    @GetMapping("/{id}")
    fun get(authentication: Authentication, @PathVariable id: UUID): DocumentResponse =
        DocumentResponse.from(documents.read(authentication.userId(), id))

    @PatchMapping("/{id}")
    fun update(
        authentication: Authentication,
        @PathVariable id: UUID,
        @Valid @RequestBody request: UpdateDocumentRequest,
    ): DocumentResponse =
        DocumentResponse.from(documents.update(authentication.userId(), id, request.toCommand()))

    @DeleteMapping("/{id}")
    fun delete(authentication: Authentication, @PathVariable id: UUID): ResponseEntity<Void> {
        documents.softDelete(authentication.userId(), id)
        return ResponseEntity.noContent().build()
    }
}
