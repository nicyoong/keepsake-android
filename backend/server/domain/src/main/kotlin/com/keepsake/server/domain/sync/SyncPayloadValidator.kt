package com.keepsake.server.domain.sync

import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.entities.EntityKind
import com.keepsake.server.domain.events.EventCategory
import com.keepsake.server.domain.relationships.NodeType
import com.keepsake.server.domain.relationships.RelationshipType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

/** Rejects a malformed payload before any row or change record is written. */
object SyncPayloadValidator {

    fun validate(type: SyncResourceType, payload: Map<String, String?>): String? = when (type) {
        SyncResourceType.DOCUMENT -> document(payload)
        SyncResourceType.ENTITY -> entity(payload)
        SyncResourceType.EVENT -> event(payload)
        SyncResourceType.RELATIONSHIP -> relationship(payload)
        else -> null
    }

    private fun document(payload: Map<String, String?>): String? {
        text(payload, "title", 300)?.let { return it }
        text(payload, "originalFilename", 255)?.let { return it }
        text(payload, "mimeType", 150)?.let { return it }
        if (payload["documentType"] !in DocumentType.entries.map { it.name }) {
            return "documentType is not valid"
        }
        payload["fileSize"]?.let { value ->
            if (value.toLongOrNull()?.let { it >= 0 } != true) return "fileSize must be zero or more"
        }
        return null
    }

    private fun entity(payload: Map<String, String?>): String? {
        if (payload["kind"] !in EntityKind.entries.map { it.name }) return "kind is not valid"
        text(payload, "canonicalName", 200)?.let { return it }
        payload["confidence"]?.let { value ->
            if (value.toFloatOrNull()?.let { it in 0f..1f } != true) return "confidence must be between 0 and 1"
        }
        return null
    }

    private fun event(payload: Map<String, String?>): String? {
        text(payload, "title", 300)?.let { return it }
        if (payload["category"] !in EventCategory.entries.map { it.name }) return "category is not valid"
        if ((payload["description"]?.length ?: 0) > 2000) return "description is too long"
        val allDay = payload["allDay"]?.toBooleanStrictOrNull() ?: return "allDay is required"
        return if (allDay) dateOnly(payload) else timed(payload)
    }

    private fun dateOnly(payload: Map<String, String?>): String? {
        val date = payload["eventDate"]?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return "eventDate is required for an all day event"
        if (payload["startAt"] != null || payload["endAt"] != null) {
            return "an all day event must not have an instant"
        }
        return if (date.year > 9999) "eventDate is out of range" else null
    }

    private fun timed(payload: Map<String, String?>): String? {
        val start = payload["startAt"]?.let { runCatching { Instant.parse(it) }.getOrNull() }
            ?: return "startAt is required for a timed event"
        val end = payload["endAt"]?.let { runCatching { Instant.parse(it) }.getOrNull() }
        if (payload["endAt"] != null && end == null) return "endAt is not a valid instant"
        if (end != null && !end.isAfter(start)) return "endAt must be after startAt"
        payload["timezone"]?.let { zone ->
            if (runCatching { ZoneId.of(zone) }.isFailure) return "timezone is not a valid zone"
        }
        return null
    }

    private fun relationship(payload: Map<String, String?>): String? {
        if (payload["sourceType"] !in NodeType.entries.map { it.name }) return "sourceType is not valid"
        if (payload["targetType"] !in NodeType.entries.map { it.name }) return "targetType is not valid"
        if (payload["relationshipType"] !in RelationshipType.entries.map { it.name }) {
            return "relationshipType is not valid"
        }
        val source = payload["sourceId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: return "sourceId is required"
        val target = payload["targetId"]?.let { runCatching { UUID.fromString(it) }.getOrNull() }
            ?: return "targetId is required"
        if (payload["sourceType"] == payload["targetType"] && source == target) {
            return "a relationship cannot point at itself"
        }
        payload["confidence"]?.let { value ->
            if (value.toFloatOrNull()?.let { it in 0f..1f } != true) return "confidence must be between 0 and 1"
        }
        return null
    }

    private fun text(payload: Map<String, String?>, field: String, max: Int): String? {
        val value = payload[field]?.trim()
        if (value.isNullOrEmpty()) return "$field is required"
        if (value.length > max) return "$field is too long"
        return null
    }
}
