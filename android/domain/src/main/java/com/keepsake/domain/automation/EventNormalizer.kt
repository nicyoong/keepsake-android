package com.keepsake.domain.automation

/** Validates event shape, schema version, aggregate type and account scope. */
class EventNormalizer {

    fun normalize(event: DomainEvent, expectedAccountId: String? = null): DomainEvent {
        require(event.schemaVersion == DomainEvent.CURRENT_SCHEMA) { "event schema version is not supported" }
        if (expectedAccountId != null) {
            require(event.accountId == expectedAccountId) { "event account does not match" }
        }
        require(AGGREGATES[event.type] == event.aggregateType) { "event aggregate type is invalid" }
        val allowed = ALLOWED[event.type].orEmpty()
        require(event.payload.keys.all { it in allowed }) { "event payload key is not allowed" }
        val required = REQUIRED[event.type].orEmpty()
        require(event.payload.keys.containsAll(required)) { "event payload is missing required fields" }
        val cleanPayload = event.payload
            .mapValues { it.value.trim() }
            .filterValues { it.isNotEmpty() }
            .toSortedMap()
        return event.copy(payload = cleanPayload)
    }

    fun supports(type: DomainEventType, version: Int): Boolean =
        version == DomainEvent.CURRENT_SCHEMA && type in AGGREGATES

    companion object {
        private val AGGREGATES = mapOf(
            DomainEventType.DOCUMENT_IMPORTED to "document",
            DomainEventType.DOCUMENT_CLASSIFIED to "document",
            DomainEventType.DOCUMENT_PROCESSED to "document",
            DomainEventType.EXTRACTED_FIELD_CONFIRMED to "document",
            DomainEventType.EXTRACTED_FIELD_UPDATED to "document",
            DomainEventType.TIMELINE_EVENT_CREATED to "timeline_event",
            DomainEventType.TIMELINE_EVENT_UPDATED to "timeline_event",
            DomainEventType.ENTITY_RELATIONSHIP_CONFIRMED to "relationship",
            DomainEventType.DOCUMENT_EXPIRATION_DETECTED to "document",
            DomainEventType.DOCUMENT_VERSION_CREATED to "document",
            DomainEventType.DOCUMENT_ARCHIVED to "document",
            DomainEventType.DOCUMENT_DELETED to "document",
            DomainEventType.SCHEDULED_DATE_REACHED to "schedule",
        )
        private val ALLOWED = mapOf(
            DomainEventType.EXTRACTED_FIELD_CONFIRMED to setOf("fieldId", "fieldName", "documentId"),
            DomainEventType.EXTRACTED_FIELD_UPDATED to setOf("fieldId", "fieldName", "documentId"),
            DomainEventType.DOCUMENT_CLASSIFIED to setOf("category"),
            DomainEventType.DOCUMENT_PROCESSED to setOf("status"),
            DomainEventType.TIMELINE_EVENT_CREATED to setOf("documentId", "category"),
            DomainEventType.TIMELINE_EVENT_UPDATED to setOf("documentId", "category"),
            DomainEventType.ENTITY_RELATIONSHIP_CONFIRMED to setOf("documentId", "relationshipType"),
            DomainEventType.DOCUMENT_EXPIRATION_DETECTED to setOf("fieldName", "documentId", "date"),
            DomainEventType.DOCUMENT_VERSION_CREATED to setOf("version"),
            DomainEventType.SCHEDULED_DATE_REACHED to setOf("workflowId", "ruleId", "dateField"),
        )
        private val REQUIRED = mapOf(
            DomainEventType.EXTRACTED_FIELD_CONFIRMED to setOf("fieldId", "fieldName"),
            DomainEventType.EXTRACTED_FIELD_UPDATED to setOf("fieldId", "fieldName"),
            DomainEventType.SCHEDULED_DATE_REACHED to setOf("workflowId", "ruleId", "dateField"),
        )
    }
}
