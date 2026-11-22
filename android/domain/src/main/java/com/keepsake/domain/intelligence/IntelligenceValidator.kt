package com.keepsake.domain.intelligence

/** Runs date, amount, duplicate and completeness checks in a deterministic order. */
object IntelligenceValidator {
    fun validate(category: DocumentCategory, fields: List<ExtractedField>): ValidationReport {
        val dates = DateOrderValidator.validate(category, fields)
        val amounts = AmountConsistencyValidator.validate(dates.fields)
        val duplicates = DuplicateValueValidator.validate(amounts.fields)
        val completeness = CompletenessValidator.validate(category, duplicates.fields)
        return ValidationReport(
            fields = completeness.fields,
            issues = dates.issues + amounts.issues + duplicates.issues + completeness.issues,
        )
    }
}
