package com.keepsake.domain.intelligence

import java.time.LocalDate

/** Flags a later date that precedes its earlier counterpart and lowers both fields. */
object DateOrderValidator {
    private data class Rule(
        val category: DocumentCategory,
        val start: String,
        val end: String,
        val code: String,
        val message: String,
    )

    private val rules = listOf(
        Rule(
            DocumentCategory.INVOICE, FieldNames.ISSUE_DATE, FieldNames.DUE_DATE,
            "due_before_issue", "Due date precedes the invoice issue date",
        ),
        Rule(
            DocumentCategory.CONTRACT, FieldNames.EFFECTIVE_DATE, FieldNames.EXPIRATION_DATE,
            "expiry_before_effective", "Expiration date precedes the effective date",
        ),
        Rule(
            DocumentCategory.INSURANCE, FieldNames.COVERAGE_START, FieldNames.COVERAGE_END,
            "coverage_end_before_start", "Coverage end precedes the coverage start",
        ),
        Rule(
            DocumentCategory.INSURANCE, FieldNames.COVERAGE_START, FieldNames.RENEWAL_DATE,
            "renewal_before_coverage", "Renewal date precedes the coverage start",
        ),
    )

    fun validate(category: DocumentCategory, fields: List<ExtractedField>): ValidationReport {
        var updated = fields
        val issues = mutableListOf<ExtractionIssue>()
        rules.filter { it.category == category }.forEach { rule ->
            val start = date(fields, rule.start)
            val end = date(fields, rule.end)
            if (start != null && end != null && end.isBefore(start)) {
                issues += ExtractionIssue(rule.code, IssueSeverity.REVIEW, rule.end, rule.message)
                updated = updated.map { field ->
                    if (field.name == rule.start || field.name == rule.end) {
                        field.copy(confidence = field.confidence.degraded())
                    } else {
                        field
                    }
                }
            }
        }
        return ValidationReport(updated, issues)
    }

    private fun date(fields: List<ExtractedField>, name: String): LocalDate? =
        fields.firstOrNull { it.name == name }?.normalizedValue?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
}
