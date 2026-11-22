package com.keepsake.domain.intelligence

/** Institution, holder, statement period, balances and a masked account identifier. */
class BankStatementExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.BANK_STATEMENT

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        context.textField(
            FieldNames.INSTITUTION,
            context.index.labeled("financial institution", "bank name", "institution"),
        )?.let(fields::add)
        context.textField(
            FieldNames.ACCOUNT_HOLDER,
            context.index.labeled("account holder"),
        )?.let(fields::add)
        context.index.labeled("statement period", "period")?.let { line ->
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
        money.labeled("opening balance", "balance brought forward")
            ?.let { fields += context.amountField(FieldNames.OPENING_BALANCE, it) }
        money.labeled("closing balance", "balance carried forward")
            ?.let { fields += context.amountField(FieldNames.CLOSING_BALANCE, it) }
        context.index.labeled("account number", "account no")?.let { line ->
            fields += context.field(
                FieldNames.ACCOUNT_MASKED,
                AccountMasker.mask(line.value),
                Confidence.HIGH,
                evidence = line.evidence,
            )
        }
        return fields
    }
}
