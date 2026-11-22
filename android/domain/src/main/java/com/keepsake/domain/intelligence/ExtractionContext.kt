package com.keepsake.domain.intelligence

/** Shared inputs for one extraction pass. The dominant currency is computed lazily. */
class ExtractionContext(
    val documentId: String,
    val index: TextIndex,
    val category: DocumentCategory,
    val dateOrder: DateOrder = DateOrder.UNKNOWN,
    val extractionVersion: Int = 1,
) {
    val currency: String? by lazy { CurrencyRegistry.dominant(index.lines.map { it.text }) }

    /** Builds a field with a temporary sequence of zero; the coordinator assigns ids. */
    fun field(
        name: String,
        value: String,
        confidence: Confidence,
        method: ExtractionMethod = ExtractionMethod.PATTERN,
        evidence: Evidence? = null,
        normalized: String = value,
        currency: String? = null,
        note: String? = null,
    ): ExtractedField = ExtractedField(
        id = ExtractedField.idFor(documentId, name, 0),
        documentId = documentId,
        name = name,
        label = FieldLabels[name] ?: name,
        sequence = 0,
        value = value,
        normalizedValue = normalized,
        currency = currency,
        confidence = confidence,
        method = method,
        evidence = evidence,
        extractionVersion = extractionVersion,
        note = note,
    )
}
