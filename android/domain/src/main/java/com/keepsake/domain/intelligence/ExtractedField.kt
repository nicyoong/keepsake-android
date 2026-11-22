package com.keepsake.domain.intelligence

/** One extracted metadata value with its evidence and review state. */
data class ExtractedField(
    val id: String,
    val documentId: String,
    val name: String,
    val label: String,
    val sequence: Int,
    val value: String,
    val normalizedValue: String,
    val currency: String? = null,
    val confidence: Confidence,
    val method: ExtractionMethod,
    val status: ReviewStatus = ReviewStatus.MACHINE,
    val evidence: Evidence? = null,
    val extractionVersion: Int = 1,
    val note: String? = null,
) {
    val isUserReviewed: Boolean
        get() = status.isUserSet

    /** A stable id for one field occurrence of one document and extraction version. */
    companion object {
        fun idFor(documentId: String, name: String, sequence: Int): String =
            "$documentId:f:$name:$sequence"
    }
}
