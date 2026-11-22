package com.keepsake.domain.intelligence

/** Text and file name supplied to a classifier. Documents never leave the device. */
data class ClassificationInput(val text: String, val fileName: String = "")

/**
 * Classification outcome. [rationale] lists signal names, never document content, so it
 * can be inspected without logging sensitive text.
 */
data class ClassificationResult(
    val category: DocumentCategory,
    val confidence: Confidence,
    val method: ExtractionMethod,
    val reviewRequired: Boolean,
    val rationale: List<String> = emptyList(),
)
