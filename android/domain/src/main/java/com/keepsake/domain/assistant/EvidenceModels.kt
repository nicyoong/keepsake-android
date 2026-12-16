package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import java.time.LocalDate
import kotlinx.serialization.Serializable

enum class RetrievalStrategy {
    STRUCTURED_FIELDS, KEYWORD_SEARCH, SEMANTIC_SEARCH, ENTITY_GRAPH, TIMELINE, RECONCILIATION,
}

@Serializable
enum class EvidenceSourceType {
    USER_CONFIRMED, MACHINE_EXTRACTED, INFERRED_RELATIONSHIP, EXTERNAL_GENERAL_KNOWLEDGE,
}

enum class EvidenceKind { FIELD, TEXT_MATCH, TIMELINE_EVENT, ENTITY, GRAPH_RELATIONSHIP, RECONCILIATION_CONFLICT, DOCUMENT_SNAPSHOT }

/**
 * One retrieved piece of evidence. It points back to a real document row, field or event
 * so every citation can be checked before an answer is delivered.
 */
data class EvidenceItem(
    val id: String,
    val documentId: String,
    val documentVersion: Int,
    val documentTitle: String,
    val kind: EvidenceKind,
    val snippet: String,
    val sourceType: EvidenceSourceType,
    val confidence: Confidence,
    val verified: Boolean,
    val strategy: RetrievalStrategy,
    val baseScore: Double,
    val fieldName: String? = null,
    val fieldId: String? = null,
    val pageNumber: Int? = null,
    val chunkId: String? = null,
    val value: String? = null,
    val normalizedValue: String? = null,
    val currency: String? = null,
    val date: LocalDate? = null,
    val category: com.keepsake.domain.intelligence.DocumentCategory? = null,
    val entityId: String? = null,
    val relatedDocumentId: String? = null,
    val documentDate: LocalDate? = null,
    val documentTimestamp: Long = 0L,
) {
    init {
        require(id.isNotBlank() && documentId.isNotBlank() && documentTitle.isNotBlank()) {
            "evidence identity is required"
        }
        require(documentVersion >= 1 && snippet.isNotBlank() && snippet.length <= MAX_SNIPPET) {
            "evidence source is invalid"
        }
        require(pageNumber == null || pageNumber >= 1) { "page number must be positive" }
        require(currency == null || CURRENCY.matches(currency)) { "currency must be three uppercase letters" }
        require(baseScore.isFinite()) { "score must be finite" }
    }

    val isUserConfirmed: Boolean get() = sourceType == EvidenceSourceType.USER_CONFIRMED

    val isInferred: Boolean get() = sourceType == EvidenceSourceType.INFERRED_RELATIONSHIP

    companion object {
        const val MAX_SNIPPET = 600
        private val CURRENCY = Regex("^[A-Z]{3}$")
    }
}
