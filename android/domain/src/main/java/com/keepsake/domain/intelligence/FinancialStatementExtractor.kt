package com.keepsake.domain.intelligence

/** Reporting period and headline figures, only when the labels are present. */
class FinancialStatementExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.FINANCIAL_STATEMENT

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        context.textField(
            FieldNames.ISSUING_ORG,
            context.index.labeled("company", "prepared by", "issuer"),
        )?.let(fields::add)
        context.index.labeled("reporting period", "financial period", "period")?.let { line ->
            val dates = DateParser.findAll(line.value, context.dateOrder)
            if (dates.size >= 2) {
                fields += context.field(
                    FieldNames.PERIOD_START,
                    DateParser.format(dates[0].date),
                    if (dates[0].ambiguous) Confidence.LOW else Confidence.HIGH,
                    evidence = line.evidence,
                )
                fields += context.field(
                    FieldNames.PERIOD_END,
                    DateParser.format(dates[1].date),
                    if (dates[1].ambiguous) Confidence.LOW else Confidence.HIGH,
                    evidence = line.evidence,
                )
            }
        }
        money.labeled("total assets")?.let { fields += context.amountField(FieldNames.AMOUNT, it) }
        money.labeled("total liabilities")?.let { fields += context.amountField(FieldNames.AMOUNT, it) }
        return fields
    }
}
