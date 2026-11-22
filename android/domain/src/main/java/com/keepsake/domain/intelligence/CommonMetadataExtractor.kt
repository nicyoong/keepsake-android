package com.keepsake.domain.intelligence

/** Title and reference fields that apply to every supported document type. */
class CommonMetadataExtractor : MetadataExtractor {
    override val category: DocumentCategory? = null

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val fields = mutableListOf<ExtractedField>()
        val labelledTitle = context.index.labeled("document title", "title", "subject")
        val fallbackLine = context.index.firstMeaningfulLine()
        val title = labelledTitle?.value
            ?: fallbackLine?.text?.trim()?.takeIf { it.length in 1..120 }
        if (title != null) {
            fields += context.field(
                FieldNames.TITLE,
                title,
                if (labelledTitle != null) Confidence.HIGH else Confidence.MEDIUM,
                evidence = labelledTitle?.evidence ?: fallbackLine?.evidence(),
            )
        }
        context.index.labeled(
            "document reference",
            "reference number",
            "reference no",
            "our ref",
            "document no",
            "ref",
        )?.let { line ->
            fields += context.field(
                FieldNames.REFERENCE,
                line.value,
                Confidence.HIGH,
                evidence = line.evidence,
            )
        }
        return fields
    }
}
