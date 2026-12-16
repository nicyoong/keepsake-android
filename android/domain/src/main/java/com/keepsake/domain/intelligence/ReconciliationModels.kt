package com.keepsake.domain.intelligence

/** A cross document observation that is backed by a field from each document. */
enum class ReconciliationKind {
    SHARED_IDENTIFIER,
    CONFLICTING_AMOUNT,
    CONFLICTING_DATE,
}

/** One side of a finding. The source evidence is carried unchanged. */
data class FieldReference(
    val documentId: String,
    val fieldId: String,
    val name: String,
    val label: String,
    val value: String,
    val currency: String? = null,
    val evidence: Evidence? = null,
) {
    companion object {
        fun of(field: ExtractedField): FieldReference = FieldReference(
            documentId = field.documentId,
            fieldId = field.id,
            name = field.name,
            label = field.label,
            value = field.value,
            currency = field.currency,
            evidence = field.evidence,
        )
    }
}

/**
 * An inconsistency between two documents. Both values stay available, and neither side
 * is marked correct. A finding never replaces a field.
 */
data class ReconciliationFinding(
    val kind: ReconciliationKind,
    val severity: IssueSeverity,
    val fieldName: String,
    val message: String,
    val left: FieldReference,
    val right: FieldReference,
) {
    val id: String
        get() = "${left.documentId}|${right.documentId}|$fieldName|$kind"
}
