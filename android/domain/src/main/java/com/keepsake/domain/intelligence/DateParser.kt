package com.keepsake.domain.intelligence

import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Finds every supported date in reading order and removes overlapping matches. */
object DateParser {
    fun findAll(text: String, order: DateOrder = DateOrder.UNKNOWN): List<ParsedDate> {
        val found = (WrittenDateParser.findAll(text) + NumericDateParser.findAll(text, order))
            .sortedBy { it.start }
        return found.filterIndexed { index, candidate ->
            index == 0 || candidate.start >= found[index - 1].end
        }
    }

    fun format(date: LocalDate): String = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
}
