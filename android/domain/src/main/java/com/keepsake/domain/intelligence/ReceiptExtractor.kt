package com.keepsake.domain.intelligence

/** Merchant, transaction date, total, payment method and reference when written. */
class ReceiptExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.RECEIPT

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val dates = DateExtractor(context.index, context.dateOrder)
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        context.textField(
            FieldNames.MERCHANT,
            context.index.labeled("merchant", "store", "vendor"),
        )?.let(fields::add)
        dates.labeled("transaction date", "purchase date", "date")
            ?.let { fields += context.dateField(FieldNames.TRANSACTION_DATE, it) }
        money.labeled("total amount", "grand total", "total")
            ?.let { fields += context.amountField(FieldNames.TOTAL, it) }
        context.textField(
            FieldNames.PAYMENT_METHOD,
            context.index.labeled("payment method", "paid by", "card type"),
        )?.let(fields::add)
        context.textField(
            FieldNames.TRANSACTION_REFERENCE,
            context.index.labeled("transaction reference", "transaction id", "receipt no"),
        )?.let(fields::add)
        return fields
    }
}
