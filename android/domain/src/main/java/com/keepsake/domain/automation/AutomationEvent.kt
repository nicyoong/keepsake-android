package com.keepsake.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class DomainEventType {
    DOCUMENT_IMPORTED,
    DOCUMENT_CLASSIFIED,
    DOCUMENT_PROCESSED,
    EXTRACTED_FIELD_CONFIRMED,
    EXTRACTED_FIELD_UPDATED,
    TIMELINE_EVENT_CREATED,
    TIMELINE_EVENT_UPDATED,
    ENTITY_RELATIONSHIP_CONFIRMED,
    DOCUMENT_EXPIRATION_DETECTED,
    DOCUMENT_VERSION_CREATED,
    DOCUMENT_ARCHIVED,
    DOCUMENT_DELETED,
    SCHEDULED_DATE_REACHED,
}

/**
 * A durable domain event. Payloads carry record references and small codes only, never
 * document text. Consumers must reload authoritative rows by aggregate id.
 */
@Serializable
data class DomainEvent(
    val id: String,
    val type: DomainEventType,
    val accountId: String,
    val aggregateType: String,
    val aggregateId: String,
    val occurredAt: Long,
    val schemaVersion: Int = CURRENT_SCHEMA,
    val payload: Map<String, String> = emptyMap(),
    val correlationId: String = id,
) {
    init {
        require(id.isNotBlank() && id.length <= MAX_ID) { "event id is invalid" }
        require(accountId.isNotBlank() && accountId.length <= MAX_ID) { "account id is invalid" }
        require(aggregateType.isNotBlank() && aggregateId.isNotBlank()) { "aggregate reference is invalid" }
        require(occurredAt >= 0) { "event time must not be negative" }
        require(schemaVersion in 1..CURRENT_SCHEMA) { "event schema is not supported" }
        require(correlationId.isNotBlank() && correlationId.length <= MAX_ID) { "correlation id is invalid" }
        require(payload.size <= MAX_PAYLOAD_FIELDS) { "event payload has too many fields" }
        require(payload.keys.none { it.lowercase() in CONTENT_KEYS }) { "event payload must not carry document content" }
        require(payload.values.all { it.length <= MAX_VALUE }) { "event payload value is too long" }
    }

    companion object {
        const val CURRENT_SCHEMA = 1
        const val MAX_ID = 120
        const val MAX_PAYLOAD_FIELDS = 12
        const val MAX_VALUE = 500
        private val CONTENT_KEYS = setOf("content", "body", "text", "fulltext", "rawtext", "extractedtext")
    }
}
