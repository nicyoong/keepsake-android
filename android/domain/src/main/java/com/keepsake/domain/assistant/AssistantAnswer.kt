package com.keepsake.domain.assistant

import kotlinx.serialization.Serializable

/** Two cited sources that disagree, kept separate with an explanation. */
@Serializable
data class AnswerContradiction(
    val fieldLabel: String,
    val left: CitationRef,
    val right: CitationRef,
    val explanation: String,
) {
    init {
        require(fieldLabel.isNotBlank() && explanation.isNotBlank()) { "a contradiction needs an explanation" }
        require(left.id != right.id) { "a contradiction needs two different citations" }
        require(left.documentId != right.documentId) { "a contradiction needs two documents" }
    }
}

/** A grounded answer with its evidence, gaps, conflicts and follow-up hints. */
@Serializable
data class AssistantAnswer(
    val text: String,
    val status: AnswerStatus,
    val confidence: AnswerConfidence,
    val claims: List<Claim> = emptyList(),
    val citations: List<CitationRef> = emptyList(),
    val missingInformation: List<String> = emptyList(),
    val contradictions: List<AnswerContradiction> = emptyList(),
    val followUpSuggestions: List<String> = emptyList(),
    val isProvisional: Boolean = false,
) {
    init {
        require(text.isNotBlank()) { "answer text is required" }
        require(citations.map { it.id }.distinct().size == citations.size) { "citation ids must be unique" }
        require(claims.flatMap { it.citationIds }.all { id -> citations.any { it.id == id } }) {
            "a claim must reference a known citation"
        }
        require(isProvisional || status != AnswerStatus.PARTIAL) { "a final answer cannot be partial" }
    }

    fun citation(id: String): CitationRef? = citations.firstOrNull { it.id == id }

    val hasEvidence: Boolean get() = citations.isNotEmpty()
}
