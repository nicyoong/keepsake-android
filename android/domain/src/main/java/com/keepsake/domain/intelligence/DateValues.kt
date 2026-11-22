package com.keepsake.domain.intelligence

import java.time.LocalDate

/** Which component comes first in a numeric date. UNKNOWN keeps ambiguity visible. */
enum class DateOrder { DAY_FIRST, MONTH_FIRST, UNKNOWN }

/** One date found in text. [ambiguous] means the written form admits two readings. */
data class ParsedDate(
    val raw: String,
    val date: LocalDate,
    val ambiguous: Boolean,
    val start: Int,
    val end: Int,
)
