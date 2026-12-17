package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.FieldNames
import java.math.BigDecimal

/** One total per currency. Amounts never mix currencies and use exact decimal arithmetic. */
data class CurrencyTotal(
    val currency: String?,
    val total: BigDecimal,
    val count: Int,
    val evidenceIds: List<String>,
)

data class AggregationResult(
    val totals: List<CurrencyTotal>,
    val excluded: List<String> = emptyList(),
) {
    val isEmpty: Boolean get() = totals.isEmpty()
    val hasMultipleCurrencies: Boolean get() = totals.map { it.currency }.distinct().size > 1
}
/** Sums financial fields with duplicate prevention, exact decimals and date filtering. */
class FinancialAggregator {
    fun aggregate(items: List<EvidenceItem>, dateRange: DateBound? = null, amount: AmountFilter? = null): AggregationResult {
        val seen = mutableSetOf<String>()
        val excluded = mutableListOf<String>()
        val grouped = linkedMapOf<String?, MutableList<EvidenceItem>>()
        for (item in items) {
            if (item.kind != EvidenceKind.FIELD || item.fieldName !in AMOUNT_FIELDS) continue
            if (!seen.add("${item.documentId}:${item.fieldId ?: item.id}")) continue
            val value = parse(item.value ?: item.normalizedValue)
            if (value == null) { excluded += item.id; continue }
            val date = item.documentDate ?: item.date
            if (dateRange != null && date != null && !dateRange.contains(date)) { excluded += item.id; continue }
            if (amount != null && !matches(item.currency, value, amount)) { excluded += item.id; continue }
            grouped.getOrPut(item.currency) { mutableListOf() } += item
        }
        val totals = grouped.map { (currency, list) ->
            val total = list.fold(BigDecimal.ZERO) { acc, item ->
                acc.add(parse(item.value ?: item.normalizedValue) ?: BigDecimal.ZERO)
            }
            CurrencyTotal(currency, total, list.size, list.map { it.id })
        }.sortedBy { it.currency ?: "" }
        return AggregationResult(totals, excluded)
    }
    private fun matches(currency: String?, value: BigDecimal, filter: AmountFilter): Boolean {
        if (filter.currency != null && filter.currency != currency) return false
        val cmp = value.compareTo(filter.amount)
        return when (filter.operator) {
            AmountOperator.AT_LEAST -> cmp >= 0
            AmountOperator.AT_MOST -> cmp <= 0
            AmountOperator.EQUAL -> cmp == 0
        }
    }
    private fun parse(raw: String?): BigDecimal? =
        raw?.replace(",", "")?.trim()?.let { runCatching { BigDecimal(it) }.getOrNull() }

    companion object {
        val AMOUNT_FIELDS = setOf(
            FieldNames.TOTAL, FieldNames.SUBTOTAL, FieldNames.TAX, FieldNames.AMOUNT,
            FieldNames.PREMIUM, FieldNames.MONETARY_OBLIGATION,
        )
    }
}
