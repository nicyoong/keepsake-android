package com.keepsake.domain.intelligence

/** Contact details and the document currency when one is explicitly written. */
class ContactCurrencyExtractor : MetadataExtractor {
    override val category: DocumentCategory? = null

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val fields = mutableListOf<ExtractedField>()
        val contact = context.index.lines.firstNotNullOfOrNull { line ->
            CONTACT.findAll(line.text).firstOrNull()?.let { match -> line to match.value }
        }
        if (contact != null) {
            fields += context.field(
                FieldNames.CONTACT,
                contact.second,
                Confidence.MEDIUM,
                evidence = contact.first.evidence(),
            )
        }
        val currency = context.currency
        if (currency != null) {
            val line = context.index.lines.firstOrNull {
                CurrencyRegistry.detect(it.text) == currency
            }
            fields += context.field(
                FieldNames.CURRENCY,
                currency,
                Confidence.MEDIUM,
                evidence = line?.evidence(),
            )
        }
        return fields
    }

    private companion object {
        val CONTACT = Regex("""[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}|\+\d[\d ()-]{7,}""")
    }
}
