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
        }
        return value
    }

    private fun normalizeAliases(aliases: List<String>): List<String> {
        val clean = aliases.map { it.trim() }.filter { it.isNotEmpty() }
        if (clean.size > 32) {
            throw BadRequestException("VALIDATION_FAILED", "At most 32 aliases are allowed")
        }
        if (clean.any { it.length > 200 }) {
            throw BadRequestException("VALIDATION_FAILED", "An alias must be at most 200 characters")
        }
        return clean.distinctBy { normalize(it) }
    }

    private fun requireText(value: String, field: String, max: Int): String {
        val clean = value.trim()
        if (clean.isEmpty()) throw BadRequestException("VALIDATION_FAILED", "$field must not be blank")
        if (clean.length > max) {
            throw BadRequestException("VALIDATION_FAILED", "$field must be at most $max characters")
        }
        return clean
    }

    private fun requirePage(page: Int, size: Int) {
        if (page < 0) throw BadRequestException("VALIDATION_FAILED", "Page must not be negative")
        if (size !in 1..100) throw BadRequestException("VALIDATION_FAILED", "Size must be between 1 and 100")
    }

    companion object {
        /** Lower case, trimmed and diacritic free, so "Jose" and "JOSÉ" share a key. */
        fun normalize(name: String): String {
            val folded = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
                .replace("\\p{Mn}+".toRegex(), "")
            return folded.lowercase(Locale.ROOT).replace("\\s+".toRegex(), " ")
        }
    }
}
