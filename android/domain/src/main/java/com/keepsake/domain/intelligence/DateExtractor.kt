package com.keepsake.domain.intelligence

import java.time.LocalDate

/** A date read from a labelled line, with the confidence that label earns. */
data class ExtractedDateValue(
    val date: LocalDate,
    val raw: String,
    val confidence: Confidence,
    val evidence: Evidence,
    val ambiguous: Boolean,
)

/** Reads a date from a labelled line. The label supplies the meaning. */
class DateExtractor(
    private val index: TextIndex,
    private val order: DateOrder,
) {
    fun labeled(vararg labels: String): ExtractedDateValue? {
        val line = index.labeled(*labels) ?: return null
        val parsed = DateParser.findAll(line.value, order).firstOrNull() ?: return null
        val written = parsed.raw.any { it.isLetter() } || parsed.raw.matches(Regex("""\d{4}-\d{2}-\d{2}"""))
        val confidence = when {
            parsed.ambiguous -> Confidence.LOW
            written -> Confidence.HIGH
            else -> Confidence.MEDIUM
        }
        return ExtractedDateValue(parsed.date, parsed.raw, confidence, line.evidence, parsed.ambiguous)
    }

    fun all(): List<ExtractedDateValue> = index.lines.flatMap { line ->
        DateParser.findAll(line.text, order).map { parsed ->
            val written = parsed.raw.any { it.isLetter() } ||
                parsed.raw.matches(Regex("""\d{4}-\d{2}-\d{2}"""))
            ExtractedDateValue(
                parsed.date,
                parsed.raw,
                when {
                    parsed.ambiguous -> Confidence.LOW
                    written -> Confidence.HIGH
                    else -> Confidence.MEDIUM
                },
                line.evidence(),
                parsed.ambiguous,
            )
        }
    }
}
