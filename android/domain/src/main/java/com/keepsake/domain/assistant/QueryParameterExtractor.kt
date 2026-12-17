package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.FieldNames
import java.math.BigDecimal
import java.time.LocalDate

/** Extracts validated parameters from normalized text. Unknown words stay search text only. */
class QueryParameterExtractor(private val today: () -> LocalDate = LocalDate::now) {
    private val amountTerm = Regex(
        "\\b(over|above|more than|at least|under|below|less than|at most|exactly)\\s+" +
            "(?:(rm|myr|usd|eur|gbp|sgd|jpy|aud|cad|\\$)\\s*)?([0-9][0-9,]*(?:\\.[0-9]{1,2})?)\\b",
    )
    private val quoted = Regex("\"([^\"]{1,120})\"")
    private val entityMarkers = listOf(
        "related to", "mentioning", "mentions", "mention", " about ", " from ",
        "who is", "tell me about", "what do you know about",
    )
    private val trailing = Regex("\\s+(last year|this year|in 20\\d{2}|that|which|who)$")

    fun extract(normalized: String, intent: AssistantIntent): QueryParameters {
        val categories = QueryVocabulary.categories(normalized)
        val fields = QueryVocabulary.fields(normalized).let { found ->
            if (intent == AssistantIntent.AGGREGATION && found.isEmpty()) {
                setOf(FieldNames.TOTAL, FieldNames.AMOUNT, FieldNames.PREMIUM, FieldNames.MONETARY_OBLIGATION)
            } else {
                found
            }
        }
        return QueryParameters(
            categories = categories,
            dateRange = DateRangeParser.parse(normalized, today()),
            amount = amount(normalized),
            entityName = entityName(normalized),
            fieldNames = fields,
            searchText = QueryVocabulary.searchText(normalized),
            latestOnly = normalized.contains("latest") || normalized.contains("most recent"),
        )
    }

    private fun amount(normalized: String): AmountFilter? {
        val match = amountTerm.find(normalized) ?: return null
        val value = runCatching { BigDecimal(match.groupValues[3].replace(",", "")) }.getOrNull() ?: return null
        val op = when (match.groupValues[1]) {
            "over", "above", "more than", "at least" -> AmountOperator.AT_LEAST
            "under", "below", "less than", "at most" -> AmountOperator.AT_MOST
            else -> AmountOperator.EQUAL
        }
        val currency = when (match.groupValues[2]) {
            "rm", "myr" -> "MYR"; "\$" -> "USD"; "" -> null
            else -> match.groupValues[2].uppercase()
        }
        return AmountFilter(op, value, currency)
    }
    private fun entityName(normalized: String): String? {
        quoted.find(normalized)?.groupValues?.get(1)?.trim()?.let { return cleanEntity(it) }
        val marker = entityMarkers.firstOrNull { normalized.contains(it) } ?: return null
        return cleanEntity(normalized.substring(normalized.indexOf(marker) + marker.length))?.ifEmpty { null }
    }
    private fun cleanEntity(text: String): String? {
        val trimmed = trailing.replace(text, "").trim().replace(Regex("^(my|the|a|an|that|those|these)\\s+"), "").trim()
        return trimmed.takeIf { it.length in 1..QueryParameters.MAX_ENTITY }
    }
}
