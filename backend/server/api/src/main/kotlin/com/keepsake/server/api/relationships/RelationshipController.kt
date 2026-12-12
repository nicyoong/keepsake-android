package com.keepsake.server.api.relationships

import com.keepsake.server.api.PageResponse
import com.keepsake.server.api.userId
import com.keepsake.server.domain.relationships.RelationshipService
import io.swagger.v3.oas.annotations.tags.Tag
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
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/relationships")
@Tag(name = "Relationships")
class RelationshipController(private val relationships: RelationshipService) {

    @PostMapping
    fun create(
        authentication: Authentication,
        @Valid @RequestBody request: CreateRelationshipRequest,
    ): ResponseEntity<RelationshipResponse> {
        val created = relationships.create(authentication.userId(), request.toCommand())
        return ResponseEntity.status(HttpStatus.CREATED).body(RelationshipResponse.from(created))
    }

    @GetMapping
    fun list(
        authentication: Authentication,
        @RequestParam(defaultValue = "0") page: Int,
        @RequestParam(defaultValue = "20") size: Int,
    ): PageResponse<RelationshipResponse> =
        PageResponse.from(relationships.list(authentication.userId(), page, size), RelationshipResponse::from)

    @GetMapping("/{id}")
    fun get(authentication: Authentication, @PathVariable id: UUID): RelationshipResponse =
        RelationshipResponse.from(relationships.get(authentication.userId(), id))

    @DeleteMapping("/{id}")
    fun delete(authentication: Authentication, @PathVariable id: UUID): ResponseEntity<Void> {
        relationships.delete(authentication.userId(), id)
        return ResponseEntity.noContent().build()
    }
}
