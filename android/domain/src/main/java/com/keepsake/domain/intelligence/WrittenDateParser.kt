package com.keepsake.domain.intelligence

import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.Locale

/** Parses ISO dates and dates written with a month name, both of which are unambiguous. */
object WrittenDateParser {
    private val monthNames = mapOf(
        "jan" to 1, "january" to 1, "feb" to 2, "february" to 2, "mar" to 3,
        "march" to 3, "apr" to 4, "april" to 4, "may" to 5, "jun" to 6,
        "june" to 6, "jul" to 7, "july" to 7, "aug" to 8, "august" to 8,
        "sep" to 9, "sept" to 9, "september" to 9, "oct" to 10,
        "october" to 10, "nov" to 11, "november" to 11, "dec" to 12,
        "december" to 12,
    )
    private val iso = Regex("""\b(\d{4})-(\d{1,2})-(\d{1,2})\b""")
    private val dayFirst = Regex("""\b(\d{1,2})[\s-]+([A-Za-z]{3,9})\.?[\s,-]+(\d{4})\b""")
    private val monthFirst = Regex(
        """\b([A-Za-z]{3,9})\.?\s+(\d{1,2})(?:st|nd|rd|th)?,?\s+(\d{4})\b""",
        RegexOption.IGNORE_CASE,
    )

    fun findAll(text: String): List<ParsedDate> {
        val found = mutableListOf<ParsedDate>()
        iso.findAll(text).forEach { match ->
            build(match.groupValues[1].toInt(), match.groupValues[2].toInt(), match.groupValues[3].toInt())
                ?.let { found += ParsedDate(match.value, it, false, match.range.first, match.range.last + 1) }
        }
        dayFirst.findAll(text).forEach { match ->
            monthNames[match.groupValues[2].lowercase(Locale.ROOT)]?.let { month ->
                build(match.groupValues[3].toInt(), month, match.groupValues[1].toInt())
                    ?.let { found += ParsedDate(match.value, it, false, match.range.first, match.range.last + 1) }
            }
        }
        monthFirst.findAll(text).forEach { match ->
            monthNames[match.groupValues[1].lowercase(Locale.ROOT)]?.let { month ->
                build(match.groupValues[3].toInt(), month, match.groupValues[2].toInt())
                    ?.let { found += ParsedDate(match.value, it, false, match.range.first, match.range.last + 1) }
            }
        }
        return found
    }

    private fun build(year: Int, month: Int, day: Int): LocalDate? = try {
        LocalDate.of(year, month, day)
    } catch (e: DateTimeParseException) {
        null
    } catch (e: java.time.DateTimeException) {
        null
    }
}
