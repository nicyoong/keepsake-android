package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import java.time.LocalDate

/** Typed, bounded retrieval requests. Every field name is checked against the allowlist. */
data class FieldEvidenceQuery(
    val fieldNames: Set<String> = emptySet(),
    val categories: Set<DocumentCategory> = emptySet(),
    val text: String? = null,
    val dateRange: DateBound? = null,
    val amount: AmountFilter? = null,
    val latestOnly: Boolean = false,
    val documentIds: List<String> = emptyList(),
    val limit: Int = 20,
) {
    init {
        require(fieldNames.all { it in QueryParameters.ALLOWED_FIELDS }) { "unknown field name" }
        require(text == null || text.length <= QueryParameters.MAX_TEXT) { "field text is too long" }
        require(limit in 1..50) { "limit must be between 1 and 50" }
        require(documentIds.all { it.isNotBlank() && it.length <= QueryParameters.MAX_ID }) { "document id is out of range" }
    }
}

data class KeywordEvidenceQuery(
    val text: String,
    val categories: Set<DocumentCategory> = emptySet(),
    val limit: Int = 10,
) {
    init {
        require(text.isNotBlank() && text.length <= QueryParameters.MAX_TEXT) { "keyword text is invalid" }
        require(limit in 1..30) { "limit must be between 1 and 30" }
    }
}

data class SemanticEvidenceQuery(
    val text: String,
    val categories: Set<DocumentCategory> = emptySet(),
    val limit: Int = 10,
) {
    init {
        require(text.isNotBlank() && text.length <= QueryParameters.MAX_TEXT) { "semantic text is invalid" }
        require(limit in 1..30) { "limit must be between 1 and 30" }
    }
}

data class TimelineEvidenceQuery(
    val categories: Set<DocumentCategory> = emptySet(),
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val limit: Int = 10,
) {
    init {
        require(from == null || to == null || !to.isBefore(from)) { "date range must be ordered" }
        require(limit in 1..50) { "limit must be between 1 and 50" }
    }
}

data class EntityEvidenceQuery(val name: String, val limit: Int = 5) {
    init {
        require(name.isNotBlank() && name.length <= QueryParameters.MAX_ENTITY) { "entity name is invalid" }
        require(limit in 1..20) { "limit must be between 1 and 20" }
    }
}

data class ConflictEvidenceQuery(val documentIds: Set<String>, val limit: Int = 10) {
    init {
        require(documentIds.all { it.isNotBlank() && it.length <= QueryParameters.MAX_ID }) { "document id is out of range" }
        require(limit in 1..30) { "limit must be between 1 and 30" }
    }
}
