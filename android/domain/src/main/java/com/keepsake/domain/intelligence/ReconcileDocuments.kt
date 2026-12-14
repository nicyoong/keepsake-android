package com.keepsake.domain.intelligence

/**
 * Compares two analyzed documents and reports the identifiers they share. It never picks
 * one value as correct and never writes a field. Rejected fields are ignored.
 */
class ReconcileDocuments {

    operator fun invoke(
        first: DocumentIntelligence,
        second: DocumentIntelligence,
    ): List<ReconciliationFinding> {
        if (first.documentId == second.documentId) return emptyList()
        val left = first.fields.filterNot { it.status == ReviewStatus.REJECTED }
        val right = second.fields.filterNot { it.status == ReviewStatus.REJECTED }
        return IDENTIFIERS.mapNotNull { name -> shared(left, right, name) }
    }

    private fun shared(
        left: List<ExtractedField>,
        right: List<ExtractedField>,
        name: String,
    ): ReconciliationFinding? {
        val a = left.firstOrNull { it.name == name } ?: return null
        val b = right.firstOrNull { it.name == name } ?: return null
        val key = key(a.value)
        if (key.isEmpty() || key != key(b.value)) return null
        return ReconciliationFinding(
            kind = ReconciliationKind.SHARED_IDENTIFIER,
            severity = IssueSeverity.INFO,
            fieldName = a.name,
            message = "Both documents have the same ${a.label.lowercase()}",
            left = FieldReference.of(a),
            right = FieldReference.of(b),
        )
    }

    /** Identifiers compare without case, spaces or punctuation, so INV-7 matches inv 7. */
    private fun key(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }

    private companion object {
        val IDENTIFIERS = listOf(
            FieldNames.REFERENCE,
            FieldNames.INVOICE_NUMBER,
            FieldNames.POLICY_NUMBER,
            FieldNames.CONTRACT_REFERENCE,
            FieldNames.TRANSACTION_REFERENCE,
            FieldNames.PAYMENT_REFERENCE,
        )
    }
}
