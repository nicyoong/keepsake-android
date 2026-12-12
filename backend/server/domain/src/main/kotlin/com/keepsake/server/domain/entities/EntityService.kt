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
    }

    fun get(ownerId: UUID, id: UUID): EntityRecord =
        entities.findById(ownerId, id) ?: throw NotFoundException("ENTITY_NOT_FOUND", "Entity not found")

    fun list(ownerId: UUID, page: Int, size: Int): PageResult<EntityRecord> {
        requirePage(page, size)
        return entities.findAll(ownerId, page, size)
    }

    fun update(
        ownerId: UUID,
        id: UUID,
        command: UpdateEntityCommand,
        now: Instant = Instant.now(),
    ): EntityRecord {
        val current = get(ownerId, id)
        val kind = command.kind ?: current.kind
        val name = command.canonicalName?.let { requireText(it, "canonicalName", 200) } ?: current.canonicalName
        val normalized = normalize(name)
        val duplicate = entities.findByNormalizedName(ownerId, kind, normalized)
        if (duplicate != null && duplicate.id != id) {
            throw ConflictException("ENTITY_ALREADY_EXISTS", "An entity with this kind and name already exists")
        }
        val updated = current.copy(
            kind = kind,
            canonicalName = name,
            normalizedName = normalized,
            aliases = command.aliases?.let { normalizeAliases(it) } ?: current.aliases,
            confidence = command.confidence?.let { requireConfidence(it) } ?: current.confidence,
            updatedAt = now,
            version = current.version + 1,
        )
        return entities.save(updated)
    }

    /** Archiving and deleting are the same soft delete; the row stays readable with its history. */
    fun archive(ownerId: UUID, id: UUID, now: Instant = Instant.now()): Boolean {
        get(ownerId, id)
        return entities.softDelete(ownerId, id, now)
    }

    private fun requireConfidence(value: Float): Float {
        if (value !in 0f..1f) {
            throw BadRequestException("VALIDATION_FAILED", "Confidence must be between 0 and 1")
