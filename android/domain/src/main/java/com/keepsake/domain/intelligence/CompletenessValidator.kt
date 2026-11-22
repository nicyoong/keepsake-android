package com.keepsake.domain.intelligence

/** Reports a missing field instead of fabricating a value for it. */
object CompletenessValidator {
    private val required = mapOf(
        DocumentCategory.INVOICE to listOf(
            FieldNames.INVOICE_NUMBER,
            FieldNames.ISSUE_DATE,
            FieldNames.TOTAL,
        ),
        DocumentCategory.RECEIPT to listOf(FieldNames.TRANSACTION_DATE, FieldNames.TOTAL),
        DocumentCategory.CONTRACT to listOf(FieldNames.CONTRACT_TITLE, FieldNames.EFFECTIVE_DATE),
        DocumentCategory.BANK_STATEMENT to listOf(
            FieldNames.INSTITUTION,
            FieldNames.PERIOD_START,
            FieldNames.PERIOD_END,
        ),
        DocumentCategory.INSURANCE to listOf(FieldNames.POLICY_NUMBER, FieldNames.POLICY_HOLDER),
    )

    fun validate(category: DocumentCategory, fields: List<ExtractedField>): ValidationReport {
        val present = fields.map { it.name }.toSet()
        val issues = required[category].orEmpty()
            .filterNot { it in present }
            .map { name ->
                ExtractionIssue(
                    "missing_field",
                    IssueSeverity.WARNING,
                    name,
                    "Missing ${FieldLabels[name] ?: name}",
                )
            }
        return ValidationReport(fields, issues)
    }
}
