package com.keepsake.domain.intelligence

/** Everything the intelligence subsystem knows about one document. */
data class DocumentIntelligence(
    val documentId: String,
    val category: DocumentCategory,
    val categoryConfidence: Confidence,
    val categoryMethod: ExtractionMethod,
    val categoryStatus: ReviewStatus = ReviewStatus.MACHINE,
    val reviewRequired: Boolean = false,
    val fields: List<ExtractedField> = emptyList(),
    val events: List<ExtractedEvent> = emptyList(),
    val entities: List<RecognizedEntity> = emptyList(),
    val issues: List<ExtractionIssue> = emptyList(),
    val extractorVersion: String,
    val extractionVersion: Int,
    val updatedAt: Long,
) {
    val needsReview: Boolean
        get() = reviewRequired ||
            categoryStatus == ReviewStatus.UNCERTAIN ||
            fields.any { it.status == ReviewStatus.UNCERTAIN } ||
            issues.any { it.severity == IssueSeverity.REVIEW }
}
