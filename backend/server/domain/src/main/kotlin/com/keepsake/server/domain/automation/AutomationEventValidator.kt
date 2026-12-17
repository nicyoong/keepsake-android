package com.keepsake.server.domain.automation

/** Validates event aggregate types, schema versions, account scope and payload keys. */
object AutomationEventValidator {
    private val AGGREGATES = mapOf(
        EventType.DOCUMENT_IMPORTED to "document", EventType.DOCUMENT_CLASSIFIED to "document",
        EventType.DOCUMENT_PROCESSED to "document", EventType.EXTRACTED_FIELD_CONFIRMED to "document",
        EventType.EXTRACTED_FIELD_UPDATED to "document", EventType.TIMELINE_EVENT_CREATED to "timeline_event",
        EventType.TIMELINE_EVENT_UPDATED to "timeline_event", EventType.ENTITY_RELATIONSHIP_CONFIRMED to "relationship",
        EventType.DOCUMENT_EXPIRATION_DETECTED to "document", EventType.DOCUMENT_VERSION_CREATED to "document",
        EventType.DOCUMENT_ARCHIVED to "document", EventType.DOCUMENT_DELETED to "document",
        EventType.SCHEDULED_DATE_REACHED to "schedule",
    )
    private val ALLOWED = mapOf(
        EventType.EXTRACTED_FIELD_CONFIRMED to setOf("fieldId", "fieldName", "documentId", "date", "category"),
        EventType.EXTRACTED_FIELD_UPDATED to setOf("fieldId", "fieldName", "documentId", "date", "category"),
        EventType.DOCUMENT_CLASSIFIED to setOf("category"), EventType.DOCUMENT_PROCESSED to setOf("status"),
        EventType.TIMELINE_EVENT_CREATED to setOf("documentId", "category"),
        EventType.TIMELINE_EVENT_UPDATED to setOf("documentId", "category"),
        EventType.ENTITY_RELATIONSHIP_CONFIRMED to setOf("documentId", "relationshipType"),
        EventType.DOCUMENT_EXPIRATION_DETECTED to setOf("fieldName", "documentId", "date"),
        EventType.DOCUMENT_VERSION_CREATED to setOf("version"),
        EventType.SCHEDULED_DATE_REACHED to setOf("workflowId", "ruleId", "dateField"),
    )
    private val REQUIRED = mapOf(
        EventType.EXTRACTED_FIELD_CONFIRMED to setOf("fieldId", "fieldName"),
        EventType.EXTRACTED_FIELD_UPDATED to setOf("fieldId", "fieldName"),
        EventType.SCHEDULED_DATE_REACHED to setOf("workflowId", "ruleId", "dateField"),
    )

    fun validate(event: DomainEvent, expectedAccountId: String? = null): DomainEvent {
        require(event.schemaVersion == 1) { "event schema is not supported" }
        if (expectedAccountId != null) require(event.accountId == expectedAccountId) { "event account does not match" }
        require(AGGREGATES[event.type] == event.aggregateType) { "event aggregate type is invalid" }
        val allowed = ALLOWED[event.type].orEmpty()
        require(event.payload.keys.all { it in allowed }) { "event payload key is not allowed" }
        require(event.payload.keys.containsAll(REQUIRED[event.type].orEmpty())) { "event payload is incomplete" }
        return event.copy(payload = event.payload.mapValues { it.value.trim() }.filterValues { it.isNotEmpty() }.toSortedMap())
    }
}
