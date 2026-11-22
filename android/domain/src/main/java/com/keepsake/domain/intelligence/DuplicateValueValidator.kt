package com.keepsake.domain.intelligence

/** Flags two different values for a field that should occur once, such as a total. */
object DuplicateValueValidator {
    private val singleValued = setOf(
        FieldNames.INVOICE_NUMBER,
        FieldNames.TOTAL,
        FieldNames.SUBTOTAL,
        FieldNames.TAX,
        FieldNames.ISSUE_DATE,
        FieldNames.DUE_DATE,
        FieldNames.EFFECTIVE_DATE,
        FieldNames.EXPIRATION_DATE,
        FieldNames.RENEWAL_DATE,
        FieldNames.CONTRACT_REFERENCE,
        FieldNames.POLICY_NUMBER,
        FieldNames.TRANSACTION_REFERENCE,
        FieldNames.TRANSACTION_DATE,
        FieldNames.OPENING_BALANCE,
        FieldNames.CLOSING_BALANCE,
    )

    fun validate(fields: List<ExtractedField>): ValidationReport {
        val conflicts = fields.filter { it.name in singleValued }
            .groupBy { it.name }
            .filterValues { group -> group.map { it.normalizedValue }.distinct().size > 1 }
        if (conflicts.isEmpty()) return ValidationReport(fields)
        val issues = conflicts.map { (name, group) ->
            ExtractionIssue(
                "conflicting_values",
                IssueSeverity.REVIEW,
                name,
                "Conflicting values for ${FieldLabels[name] ?: name}: ${group.map { it.value }.distinct().joinToString()}",
            )
        }
        val updated = fields.map { field ->
            if (field.name in conflicts) {
                field.copy(confidence = field.confidence.degraded())
            } else {
                field
            }
        }
        return ValidationReport(updated, issues)
    }
}
