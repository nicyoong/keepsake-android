package com.keepsake.domain.assistant

import java.time.LocalDate
import java.time.YearMonth

/** Parses relative date phrases into a closed civil date range. */
object DateRangeParser {
    private val LAST_DAYS = Regex("\\b(?:last|past)\\s+(\\d{1,3})\\s+days?\\b")
    private val NEXT_DAYS = Regex("\\bnext\\s+(\\d{1,3})\\s+days?\\b")
    private val EXPLICIT_YEAR = Regex("\\b(?:in|during|for)\\s+(20\\d{2})\\b")

    fun parse(normalized: String, today: LocalDate): DateBound? {
        fun year(value: Int) = DateBound(LocalDate.of(value, 1, 1), LocalDate.of(value, 12, 31))
        fun month(value: YearMonth) = DateBound(value.atDay(1), value.atEndOfMonth())
        fun window(regex: Regex, from: (Int) -> LocalDate, to: (Int) -> LocalDate): DateBound? =
            regex.find(normalized)?.let { match ->
                val days = match.groupValues[1].toInt().coerceIn(1, MAX_DAYS)
                DateBound(from(days), to(days))
            }
        return when {
            normalized.contains("last year") -> year(today.year - 1)
            normalized.contains("this year") || normalized.contains("current year") -> year(today.year)
            normalized.contains("next year") -> year(today.year + 1)
            normalized.contains("last month") -> month(YearMonth.from(today).minusMonths(1))
            normalized.contains("this month") -> month(YearMonth.from(today))
            normalized.contains("today") -> DateBound(today, today)
            normalized.contains("yesterday") -> DateBound(today.minusDays(1), today.minusDays(1))
            normalized.contains("soon") || normalized.contains("upcoming") ->
                DateBound(today, today.plusDays(UPCOMING_DAYS))
            else -> window(NEXT_DAYS, { today }, { today.plusDays(it.toLong()) })
                ?: window(LAST_DAYS, { today.minusDays(it.toLong()) }, { today })
                ?: EXPLICIT_YEAR.find(normalized)?.let { year(it.groupValues[1].toInt()) }
        }
    }

    const val UPCOMING_DAYS = 90L
    private const val MAX_DAYS = 3650
}
