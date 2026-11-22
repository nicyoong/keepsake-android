package com.keepsake.domain.intelligence

/** A label and the value written after it on the same line. */
data class LabeledText(
    val label: String,
    val line: LocatedLine,
    val value: String,
    val valueStart: Int,
    val valueEnd: Int,
) {
    /** Evidence covers the whole line so the value keeps its label context. */
    val evidence: Evidence
        get() = line.evidence()
}
