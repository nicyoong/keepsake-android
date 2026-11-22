package com.keepsake.domain.intelligence

import java.math.BigDecimal

/** One amount found in text. [ambiguous] marks a decimal comma with no thousands mark. */
data class ParsedAmount(
    val raw: String,
    val value: BigDecimal,
    val currency: String?,
    val ambiguous: Boolean,
    val start: Int,
    val end: Int,
)
