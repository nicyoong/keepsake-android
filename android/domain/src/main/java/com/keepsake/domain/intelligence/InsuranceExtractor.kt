package com.keepsake.domain.intelligence

/** Provider, policy details, coverage period, renewal date and premium. */
class InsuranceExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.INSURANCE

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val dates = DateExtractor(context.index, context.dateOrder)
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        context.textField(
            FieldNames.PROVIDER,
            context.index.labeled("provider", "insurer", "insurance company"),
        )?.let(fields::add)
        context.textField(
            FieldNames.POLICY_NUMBER,
            context.index.labeled("policy number", "policy no"),
        )?.let(fields::add)
        context.textField(
            FieldNames.POLICY_HOLDER,
            context.index.labeled("policy holder", "insured", "policyholder"),
        )?.let(fields::add)
        context.index.labeled("coverage period", "period of cover")?.let { line ->
            val datesFound = DateParser.findAll(line.value, context.dateOrder)
            if (datesFound.size >= 2) {
                fields += context.field(
                    FieldNames.COVERAGE_START,
                    DateParser.format(datesFound[0].date),
                    if (datesFound[0].ambiguous) Confidence.LOW else Confidence.HIGH,
                    evidence = line.evidence,
                )
                fields += context.field(
                    FieldNames.COVERAGE_END,
                    DateParser.format(datesFound[1].date),
                    if (datesFound[1].ambiguous) Confidence.LOW else Confidence.HIGH,
                    evidence = line.evidence,
                )
            }
        }
        dates.labeled("coverage start", "cover start")?.let { fields += context.dateField(FieldNames.COVERAGE_START, it) }
        dates.labeled("coverage end", "cover end")?.let { fields += context.dateField(FieldNames.COVERAGE_END, it) }
        dates.labeled("renewal date", "renews on")?.let { fields += context.dateField(FieldNames.RENEWAL_DATE, it) }
        money.labeled("premium", "annual premium", "total premium")
            ?.let { fields += context.amountField(FieldNames.PREMIUM, it) }
        return fields
    }
}
