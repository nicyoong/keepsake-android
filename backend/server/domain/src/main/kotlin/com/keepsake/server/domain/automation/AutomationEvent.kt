package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class EventType {
    DOCUMENT_IMPORTED, DOCUMENT_CLASSIFIED, DOCUMENT_PROCESSED, EXTRACTED_FIELD_CONFIRMED,
    EXTRACTED_FIELD_UPDATED, TIMELINE_EVENT_CREATED, TIMELINE_EVENT_UPDATED,
    ENTITY_RELATIONSHIP_CONFIRMED, DOCUMENT_EXPIRATION_DETECTED, DOCUMENT_VERSION_CREATED,
    DOCUMENT_ARCHIVED, DOCUMENT_DELETED, SCHEDULED_DATE_REACHED,
}

/** A durable event references authoritative records and carries no document text. */
@Serializable
data class DomainEvent(
    val id: String, val accountId: String, val type: EventType, val aggregateType: String,
    val aggregateId: String, val occurredAt: Long, val schemaVersion: Int = 1,
    val payload: Map<String, String> = emptyMap(), val correlationId: String = id,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && aggregateId.isNotBlank()) { "event identity is required" }
        require(aggregateType.isNotBlank() && correlationId.isNotBlank()) { "event reference is required" }
        require(occurredAt >= 0 && schemaVersion == 1) { "event version or time is invalid" }
        require(payload.size <= 12 && payload.values.all { it.length <= 500 }) { "event payload is too large" }
        require(payload.keys.none { it.lowercase() in CONTENT_KEYS }) { "event payload must not carry content" }
    }

    companion object {
        private val CONTENT_KEYS = setOf("content", "body", "text", "fulltext", "rawtext", "extractedtext")
    }
}
