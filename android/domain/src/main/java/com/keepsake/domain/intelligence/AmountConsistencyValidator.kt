package com.keepsake.domain.intelligence

import java.math.BigDecimal

/** Checks that subtotal plus tax equals the total within one cent. */
object AmountConsistencyValidator {
    private val tolerance = BigDecimal("0.01")

    fun validate(fields: List<ExtractedField>): ValidationReport {
        val subtotal = amount(fields, FieldNames.SUBTOTAL) ?: return ValidationReport(fields)
        val tax = amount(fields, FieldNames.TAX) ?: return ValidationReport(fields)
        val total = amount(fields, FieldNames.TOTAL) ?: return ValidationReport(fields)
        if ((subtotal + tax - total).abs() <= tolerance) return ValidationReport(fields)
        return ValidationReport(
            fields = fields.map {
                if (it.name == FieldNames.TOTAL) {
                    it.copy(confidence = it.confidence.degraded())
                } else {
                    it
                }
            },
            issues = listOf(
                ExtractionIssue(
                    "total_mismatch",
                    IssueSeverity.REVIEW,
                    FieldNames.TOTAL,
                    "Subtotal plus tax does not equal the total, review the amounts",
                ),
            ),
        )
    }

    private fun amount(fields: List<ExtractedField>, name: String): BigDecimal? =
        fields.firstOrNull { it.name == name }?.normalizedValue
            ?.let { runCatching { BigDecimal(it) }.getOrNull() }
}
