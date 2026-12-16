package com.keepsake.domain.assistant

/** Result of checking an answer against the evidence that was actually retrieved. */
data class ValidationOutcome(
    val valid: Boolean,
    val answer: AssistantAnswer,
    val invalidCitations: List<String> = emptyList(),
    val rejectedClaims: List<String> = emptyList(),
)

/** Rejects fabricated citations, unsupported claims and ungrounded answers. */
class GroundedAnswerValidator {
    fun validate(answer: AssistantAnswer, retrieval: RetrievalResult): ValidationOutcome {
        val allowed = retrieval.items.associateBy { it.id }
        val invalid = answer.citations.filterNot { matches(it, allowed) }.map { it.id }
        val validIds = answer.citations.map { it.id }.toSet() - invalid.toSet()
        val rejected = answer.claims.filter { claim ->
            claim.citationIds.isEmpty() || claim.citationIds.any { id -> id !in validIds }
        }.map { it.id }
        val claims = answer.claims.filterNot { it.id in rejected }
        val citations = answer.citations.filter { citation ->
            citation.id in validIds && claims.any { citation.id in it.citationIds }
        }
        val grounded = answer.status == AnswerStatus.GROUNDED || answer.status == AnswerStatus.CONTRADICTORY
        val valid = invalid.isEmpty() && rejected.isEmpty() && (!grounded || claims.isNotEmpty())
        val status = if (!valid && grounded && claims.isEmpty()) AnswerStatus.UNSUPPORTED else answer.status
        val repaired = answer.copy(status = status, claims = claims, citations = citations, isProvisional = false)
        return ValidationOutcome(valid, repaired, invalid, rejected)
    }

    private fun matches(citation: CitationRef, allowed: Map<String, EvidenceItem>): Boolean {
        val item = allowed[citation.evidenceId ?: return false] ?: return false
        if (citation.documentId != item.documentId || citation.documentVersion != item.documentVersion) return false
        if (citation.pageNumber != null && citation.pageNumber != item.pageNumber) return false
        if (citation.fieldId != null && citation.fieldId != item.fieldId) return false
        return item.snippet.contains(citation.snippet.trim())
    }
}
