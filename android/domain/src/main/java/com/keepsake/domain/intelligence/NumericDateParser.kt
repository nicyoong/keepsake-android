package com.keepsake.domain.intelligence

import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Parses dates written as 04/05/2026 or 04.05.2026. When both leading components are
 * twelve or less and the order is UNKNOWN, the result is marked ambiguous and a
 * day first reading is kept for display. The value is never silently authoritative.
 */
object NumericDateParser {
    private val numeric = Regex("""\b(\d{1,2})([/.])(\d{1,2})\2(\d{4})\b""")

    fun findAll(text: String, order: DateOrder): List<ParsedDate> = numeric.findAll(text)
        .mapNotNull { match ->
            val first = match.groupValues[1].toInt()
            val second = match.groupValues[3].toInt()
            val year = match.groupValues[4].toInt()
            val dayFirst = when (order) {
                DateOrder.DAY_FIRST -> true
                DateOrder.MONTH_FIRST -> false
                DateOrder.UNKNOWN -> first > 12 || second <= 12
            }
            val ambiguous = order == DateOrder.UNKNOWN && first <= 12 && second <= 12
            build(year, if (dayFirst) second else first, if (dayFirst) first else second)
                ?.let { ParsedDate(match.value, it, ambiguous, match.range.first, match.range.last + 1) }
        }
        .toList()

    private fun build(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(year, month, day)
    } catch (e: DateTimeParseException) {
        null
    } catch (e: java.time.DateTimeException) {
        null
    }
}
