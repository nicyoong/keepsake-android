package com.keepsake.server.domain.automation

import kotlinx.serialization.Serializable

@Serializable
data class SuggestionRecord(
    val id: String, val accountId: String, val template: String, val documentId: String,
    val fieldId: String?, val fieldName: String, val value: String, val evidenceSummary: String,
    val uncertain: Boolean, val dedupeKey: String, val status: String = "PENDING",
    val createdAt: Long, val decidedAt: Long? = null,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && documentId.isNotBlank()) { "suggestion identity is required" }
        require(dedupeKey.isNotBlank() && fieldName.isNotBlank() && value.isNotBlank()) { "suggestion evidence is required" }
    }
}

data class PendingEvent(val event: DomainEvent, val attempts: Int)

data class AuditRecord(
    val id: String, val accountId: String, val executionId: String? = null,
    val eventId: String? = null, val ruleId: String? = null, val phase: String,
    val message: String, val occurredAt: Long,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && phase.isNotBlank() && message.isNotBlank()) { "audit record is invalid" }
    }
}
