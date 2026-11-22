package com.keepsake.domain.intelligence

import com.keepsake.core.model.EntityKind

/** A named mention recognized in a document. The surface form is preserved. */
data class RecognizedEntity(
    val kind: EntityKind,
    val surface: String,
    val normalizedName: String,
    val mentions: Int = 1,
    val confidence: Confidence,
    val evidence: Evidence? = null,
)

/** A validation problem worth showing during review. */
data class ExtractionIssue(
    val code: String,
    val severity: IssueSeverity,
    val fieldName: String?,
    val message: String,
)
