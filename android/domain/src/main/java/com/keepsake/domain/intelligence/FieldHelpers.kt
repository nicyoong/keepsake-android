package com.keepsake.domain.intelligence

internal fun ExtractionContext.textField(
    name: String,
    line: LabeledText?,
    confidence: Confidence = Confidence.HIGH,
): ExtractedField? = line?.let {
    field(name, it.value, confidence, evidence = it.evidence)
}

internal fun ExtractionContext.amountField(
    name: String,
    amount: ExtractedAmountValue,
): ExtractedField = field(
    name,
    amount.value.toPlainString(),
    amount.confidence,
    evidence = amount.evidence,
    normalized = amount.value.toPlainString(),
    currency = amount.currency,
)
