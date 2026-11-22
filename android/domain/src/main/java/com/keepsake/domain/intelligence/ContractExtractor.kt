package com.keepsake.domain.intelligence

/** Contract title, dates, reference and identifiable monetary obligations. */
class ContractExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.CONTRACT

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val dates = DateExtractor(context.index, context.dateOrder)
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        val titled = context.index.labeled("contract title", "agreement title", "title")
        context.textField(FieldNames.CONTRACT_TITLE, titled, Confidence.HIGH)?.let(fields::add)
        if (titled == null) {
            context.index.firstMeaningfulLine()?.text?.trim()
                ?.takeIf { it.length in 1..120 }
                ?.let {
                    fields += context.field(
                        FieldNames.CONTRACT_TITLE,
                        it,
                        Confidence.MEDIUM,
                        evidence = context.index.firstMeaningfulLine()?.evidence(),
                    )
                }
        }
        dates.labeled("effective date", "effective from")?.let { fields += context.dateField(FieldNames.EFFECTIVE_DATE, it) }
        dates.labeled("expiration date", "expiry date", "end date")?.let { fields += context.dateField(FieldNames.EXPIRATION_DATE, it) }
        dates.labeled("renewal date", "renews on")?.let { fields += context.dateField(FieldNames.RENEWAL_DATE, it) }
        context.textField(
            FieldNames.CONTRACT_REFERENCE,
            context.index.labeled("contract reference", "agreement no", "contract no"),
        )?.let(fields::add)
        money.labeled("contract value", "contract sum", "consideration", "fees")
            ?.let { fields += context.amountField(FieldNames.MONETARY_OBLIGATION, it) }
        return fields
    }
}
