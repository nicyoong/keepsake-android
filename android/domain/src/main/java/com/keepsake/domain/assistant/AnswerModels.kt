package com.keepsake.domain.assistant

import kotlinx.serialization.Serializable

@Serializable
enum class AnswerStatus {
    GROUNDED, PARTIAL, INSUFFICIENT_EVIDENCE, CONTRADICTORY, GENERAL_INFORMATION, UNSUPPORTED, FAILED,
}

@Serializable
enum class AnswerConfidence { HIGH, MEDIUM, LOW }

/** One factual statement. Every claim keeps the ids of the citations that support it. */
@Serializable
data class Claim(
    val id: String,
    val text: String,
    val citationIds: List<String>,
    val confidence: AnswerConfidence = AnswerConfidence.MEDIUM,
) {
    init {
        require(id.isNotBlank() && text.isNotBlank()) { "claim text is required" }
        require(citationIds == citationIds.distinct()) { "claim citations must be unique" }
    }
}

/** A citation that points to one stored document row and the evidence that supports it. */
@Serializable
data class CitationRef(
    val id: String,
    val documentId: String,
    val documentVersion: Int,
    val snippet: String,
    val sourceType: EvidenceSourceType,
    val sourceVerified: Boolean,
    val pageNumber: Int? = null,
    val fieldId: String? = null,
    val evidenceId: String? = null,
    val documentTitle: String? = null,
) {
    init {
        require(id.isNotBlank() && documentId.isNotBlank()) { "citation identity is required" }
        require(documentVersion >= 1 && snippet.isNotBlank() && snippet.length <= MAX_SNIPPET) {
            "citation source is invalid"
        }
        require(pageNumber == null || pageNumber >= 1) { "page number must be positive" }
    }

    val isUserConfirmed: Boolean get() = sourceType == EvidenceSourceType.USER_CONFIRMED

    val isInferred: Boolean get() = sourceType == EvidenceSourceType.INFERRED_RELATIONSHIP

    companion object {
        const val MAX_SNIPPET = 600
    }
}
