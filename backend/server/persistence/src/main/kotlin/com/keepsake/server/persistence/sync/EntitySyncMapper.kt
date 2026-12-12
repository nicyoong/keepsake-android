package com.keepsake.server.persistence.sync

import com.keepsake.server.domain.entities.EntityService
import com.keepsake.server.persistence.entities.EntityJpaEntity
import java.time.Instant
import java.util.UUID

/** Maps a normalized entity to the sync payload and back. */
object EntitySyncMapper {

    fun payload(row: EntityJpaEntity): Map<String, String?> = mapOf(
        "kind" to row.kind,
        "canonicalName" to row.canonicalName,
        "normalizedName" to row.normalizedName,
        "aliases" to row.aliases.joinToString("\n"),
        "confidence" to row.confidence.toString(),
    )

    fun apply(row: EntityJpaEntity, payload: Map<String, String?>, now: Instant) {
        row.kind = payload.getValue("kind").orEmpty()
        row.canonicalName = payload.getValue("canonicalName").orEmpty()
        row.normalizedName = payload["normalizedName"] ?: EntityService.normalize(row.canonicalName)
        row.aliases = payload["aliases"]?.split("\n")?.filter { it.isNotBlank() } ?: emptyList()
        row.confidence = payload["confidence"]?.toFloatOrNull() ?: 1f
        row.updatedAt = now
    }

    fun newRow(ownerId: UUID, id: UUID, now: Instant, payload: Map<String, String?>): EntityJpaEntity =
        EntityJpaEntity(id = id, ownerId = ownerId, createdAt = now).also { apply(it, payload, now) }
}
