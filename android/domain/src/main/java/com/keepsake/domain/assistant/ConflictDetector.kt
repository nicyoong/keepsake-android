package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.FieldLabels
import com.keepsake.domain.intelligence.FieldNames
import java.math.BigDecimal
import java.time.LocalDate

/** Detects conflicting structured values across documents without preferring either side. */
class ConflictDetector {
    fun detect(items: List<EvidenceItem>): List<EvidenceConflict> {
        val fields = items.filter { it.kind == EvidenceKind.FIELD && it.fieldName in COMPARABLE && it.value != null }
        val conflicts = mutableListOf<EvidenceConflict>()
        for ((name, group) in fields.groupBy { it.fieldName!! }) {
            val perDocument = group.groupBy { it.documentId }.values.map { it.first() }
            for (left in perDocument) for (right in perDocument) {
                if (left.documentId >= right.documentId || !differs(left, right)) continue
                conflicts += EvidenceConflict(name, FieldLabels[name] ?: name, left, right, explain(left, right))
            }
        }
        return conflicts.sortedWith(compareBy({ it.fieldName }, { it.left.documentId }, { it.right.documentId }))
    }

    private fun differs(left: EvidenceItem, right: EvidenceItem): Boolean = when (left.fieldName) {
        in DATE_FIELDS -> {
            val a = left.date ?: parseDate(left.normalizedValue ?: left.value)
            val b = right.date ?: parseDate(right.normalizedValue ?: right.value)
            a != null && b != null && a != b
        }
        in AMOUNT_FIELDS -> left.currency != null && left.currency == right.currency &&
            parseDecimal(left.value)?.let { a -> parseDecimal(right.value)?.let { b -> a.compareTo(b) != 0 } } == true
        else -> (left.normalizedValue ?: left.value ?: "").trim().lowercase() !=
            (right.normalizedValue ?: right.value ?: "").trim().lowercase()
    }

    private fun explain(left: EvidenceItem, right: EvidenceItem): String {
        fun shown(item: EvidenceItem) = item.value + (item.currency?.let { " $it" } ?: "")
        return "${left.documentTitle} states ${shown(left)} and ${right.documentTitle} states ${shown(right)}. " +
            "The sources disagree, so neither value is preferred."
    }

    private fun parseDate(raw: String?): LocalDate? =
        raw?.trim()?.let { runCatching { LocalDate.parse(it) }.getOrNull() }

    private fun parseDecimal(raw: String?): BigDecimal? =
        raw?.replace(",", "")?.trim()?.let { runCatching { BigDecimal(it) }.getOrNull() }

    companion object {
        val DATE_FIELDS = setOf(
            FieldNames.DOCUMENT_DATE, FieldNames.EFFECTIVE_DATE, FieldNames.EXPIRATION_DATE,
            FieldNames.ISSUE_DATE, FieldNames.DUE_DATE, FieldNames.TRANSACTION_DATE,
            FieldNames.RENEWAL_DATE, FieldNames.COVERAGE_START, FieldNames.COVERAGE_END,
            FieldNames.PERIOD_START, FieldNames.PERIOD_END,
        )
        val AMOUNT_FIELDS = setOf(
            FieldNames.TOTAL, FieldNames.SUBTOTAL, FieldNames.TAX, FieldNames.AMOUNT,
            FieldNames.PREMIUM, FieldNames.MONETARY_OBLIGATION, FieldNames.OPENING_BALANCE, FieldNames.CLOSING_BALANCE,
        )
        val IDENTIFIER_FIELDS = setOf(
            FieldNames.INVOICE_NUMBER, FieldNames.POLICY_NUMBER, FieldNames.CONTRACT_REFERENCE,
            FieldNames.REFERENCE, FieldNames.PAYMENT_REFERENCE, FieldNames.TRANSACTION_REFERENCE,
        )
        val COMPARABLE = DATE_FIELDS + AMOUNT_FIELDS + IDENTIFIER_FIELDS
    }
}
