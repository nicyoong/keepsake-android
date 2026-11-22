package com.keepsake.domain.intelligence

/** Fields after cross field checks, plus the issues those checks found. */
data class ValidationReport(
    val fields: List<ExtractedField>,
    val issues: List<ExtractionIssue> = emptyList(),
)
