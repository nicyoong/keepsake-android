package com.keepsake.server.domain.entities

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ConflictException
import com.keepsake.server.common.NotFoundException
import com.keepsake.server.common.PageResult
import java.text.Normalizer
import java.time.Instant
import java.util.Locale
import java.util.UUID

data class CreateEntityCommand(
    val kind: EntityKind,
    val canonicalName: String,
    val aliases: List<String>,
    val confidence: Float?,
)

data class UpdateEntityCommand(
    val kind: EntityKind?,
    val canonicalName: String?,
    val aliases: List<String>?,
    val confidence: Float?,
)

class EntityService(private val entities: EntityRepository) {

    fun create(ownerId: UUID, command: CreateEntityCommand, now: Instant = Instant.now()): EntityRecord {
        val name = requireText(command.canonicalName, "canonicalName", 200)
        val normalized = normalize(name)
        if (entities.findByNormalizedName(ownerId, command.kind, normalized) != null) {
            throw ConflictException("ENTITY_ALREADY_EXISTS", "An entity with this kind and name already exists")
        }
        val entity = EntityRecord(
            id = UUID.randomUUID(),
            ownerId = ownerId,
            kind = command.kind,
            canonicalName = name,
            normalizedName = normalized,
            aliases = normalizeAliases(command.aliases),
            confidence = requireConfidence(command.confidence ?: 1f),
            createdAt = now,
            updatedAt = now,
        )
        return entities.save(entity)
