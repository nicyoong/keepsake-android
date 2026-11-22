package com.keepsake.domain.intelligence

/** Common date fields. Ambiguous dates keep low confidence and a review note. */
class DocumentDateExtractor : MetadataExtractor {
    override val category: DocumentCategory? = null

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val dates = DateExtractor(context.index, context.dateOrder)
        val fields = mutableListOf<ExtractedField>()
        dates.labeled("document date", "dated", "date")?.let { value ->
            fields += context.dateField(FieldNames.DOCUMENT_DATE, value)
        }
        dates.labeled("effective date", "effective from", "commencement date")?.let { value ->
            fields += context.dateField(FieldNames.EFFECTIVE_DATE, value)
        }
        dates.labeled("expiration date", "expiry date", "valid until", "expires on")?.let { value ->
            fields += context.dateField(FieldNames.EXPIRATION_DATE, value)
        }
        return fields
    }
}

internal fun ExtractionContext.dateField(name: String, value: ExtractedDateValue): ExtractedField =
    field(
        name,
        DateParser.format(value.date),
        value.confidence,
        evidence = value.evidence,
        normalized = DateParser.format(value.date),
        note = if (value.ambiguous) "Ambiguous date format, review the original" else null,
    )
