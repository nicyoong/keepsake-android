package com.keepsake.domain.intelligence

import java.math.BigDecimal

/** An amount read from a labelled line. */
data class ExtractedAmountValue(
    val value: BigDecimal,
    val raw: String,
    val currency: String?,
    val confidence: Confidence,
    val evidence: Evidence,
    val ambiguous: Boolean,
)

/**
 * Reads the first amount after a label. A written currency earns HIGH, a document wide
 * currency earns MEDIUM, and an amount with no currency or an ambiguous decimal comma is
 * LOW. An integer without a currency is never treated as authoritative.
 */
class AmountExtractor(
    private val index: TextIndex,
    private val documentCurrency: String?,
) {
    fun labeled(vararg labels: String): ExtractedAmountValue? {
        val line = index.labeled(*labels) ?: return null
        val parsed = AmountParser.findAll(line.value).firstOrNull() ?: return null
        val currency = parsed.currency ?: documentCurrency
        val confidence = when {
            parsed.ambiguous || currency == null -> Confidence.LOW
            parsed.currency != null -> Confidence.HIGH
            else -> Confidence.MEDIUM
        }
        return ExtractedAmountValue(
            parsed.value,
            parsed.raw,
            currency,
            confidence,
            line.evidence,
            parsed.ambiguous,
        )
    }
}
