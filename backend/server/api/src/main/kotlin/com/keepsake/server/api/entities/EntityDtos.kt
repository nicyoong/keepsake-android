package com.keepsake.server.api.entities

import com.keepsake.server.domain.entities.CreateEntityCommand
import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.entities.EntityRecord
import com.keepsake.server.domain.entities.UpdateEntityCommand
import jakarta.validation.constraints.DecimalMax
import jakarta.validation.constraints.DecimalMin
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size
import java.time.Instant
import java.util.UUID

data class CreateEntityRequest(
    @field:NotNull val kind: EntityKind,
    @field:NotBlank @field:Size(max = 200) val canonicalName: String,
    @field:Size(max = 32) val aliases: List<@Size(max = 200) String> = emptyList(),
    @field:DecimalMin("0.0") @field:DecimalMax("1.0") val confidence: Float? = null,
) {
    fun toCommand() = CreateEntityCommand(kind, canonicalName, aliases, confidence)
}

data class UpdateEntityRequest(
    val kind: EntityKind? = null,
    @field:Size(max = 200) val canonicalName: String? = null,
    @field:Size(max = 32) val aliases: List<@Size(max = 200) String>? = null,
    @field:DecimalMin("0.0") @field:DecimalMax("1.0") val confidence: Float? = null,
) {
    fun toCommand() = UpdateEntityCommand(kind, canonicalName, aliases, confidence)
}

data class EntityResponse(
    val id: UUID,
    val kind: EntityKind,
    val canonicalName: String,
    val aliases: List<String>,
    val confidence: Float,
    val createdAt: Instant,
    val updatedAt: Instant,
    val version: Long,
) {
    companion object {
        fun from(entity: EntityRecord) = EntityResponse(
            id = entity.id,
            kind = entity.kind,
            canonicalName = entity.canonicalName,
            aliases = entity.aliases,
            confidence = entity.confidence,
            createdAt = entity.createdAt,
            updatedAt = entity.updatedAt,
            version = entity.version,
        )
    }
}
