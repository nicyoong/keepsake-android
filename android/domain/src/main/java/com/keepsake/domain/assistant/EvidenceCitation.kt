package com.keepsake.domain.assistant

/** Maps retrieved evidence to citations without changing its provenance. */
object EvidenceCitations {
    fun citation(id: String, item: EvidenceItem): CitationRef = CitationRef(
        id = id,
        documentId = item.documentId,
        documentVersion = item.documentVersion,
        snippet = item.snippet.take(CitationRef.MAX_SNIPPET),
        sourceType = item.sourceType,
        sourceVerified = item.verified,
        pageNumber = item.pageNumber,
        fieldId = item.fieldId,
        evidenceId = item.id,
        documentTitle = item.documentTitle,
    )

    fun describeSource(item: EvidenceItem): String = when (item.sourceType) {
        EvidenceSourceType.USER_CONFIRMED -> "confirmed by you"
        EvidenceSourceType.MACHINE_EXTRACTED -> "extracted automatically"
        EvidenceSourceType.INFERRED_RELATIONSHIP -> "inferred from relationships"
        EvidenceSourceType.EXTERNAL_GENERAL_KNOWLEDGE -> "general knowledge"
    }
}
