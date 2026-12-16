package com.keepsake.domain.assistant

import java.math.BigDecimal
import java.time.LocalDate

enum class AssistantIntent {
    DOCUMENT_SEARCH, FIELD_LOOKUP, ENTITY_LOOKUP, TIMELINE_QUERY,
    AGGREGATION, COMPARISON, MULTI_DOCUMENT_REASONING, GENERAL_INFORMATION,
}

enum class AmountOperator { AT_LEAST, AT_MOST, EQUAL }

/** A typed amount filter. The value keeps its exact decimal scale. */
data class AmountFilter(
    val operator: AmountOperator,
    val amount: BigDecimal,
    val currency: String? = null,
) {
    init {
        require(amount.signum() >= 0) { "amount must not be negative" }
        require(currency == null || CURRENCY.matches(currency)) { "currency must be three uppercase letters" }
    }

    companion object {
        private val CURRENCY = Regex("^[A-Z]{3}$")
    }
}

/** A closed civil date range. A date only value never becomes a UTC instant. */
data class DateBound(val from: LocalDate? = null, val to: LocalDate? = null) {
    init {
        require(from == null || to == null || !to.isBefore(from)) { "date range must be ordered" }
    }

    val isEmpty: Boolean get() = from == null && to == null

    fun contains(date: LocalDate): Boolean =
        (from == null || !date.isBefore(from)) && (to == null || !date.isAfter(to))
}

/** The result of understanding one user question. No provider output reaches this model. */
data class InterpretedQuery(
    val raw: String,
    val normalized: String,
    val intent: AssistantIntent,
    val parameters: QueryParameters = QueryParameters(),
    val requiresClarification: Boolean = false,
    val clarificationQuestion: String? = null,
    val suspectedInjection: Boolean = false,
) {
    init {
        require(raw.isNotBlank()) { "question must not be blank" }
        require(normalized.isNotBlank()) { "normalized question must not be blank" }
        require(!requiresClarification || clarificationQuestion != null) {
            "a clarification needs a question"
        }
    }
}
