package com.keepsake.domain.intelligence

/** Invoice identity, parties, dates and amounts. Missing values are simply omitted. */
class InvoiceExtractor : MetadataExtractor {
    override val category: DocumentCategory? = DocumentCategory.INVOICE

    override fun extract(context: ExtractionContext): List<ExtractedField> {
        val dates = DateExtractor(context.index, context.dateOrder)
        val money = AmountExtractor(context.index, context.currency)
        val fields = mutableListOf<ExtractedField>()
        listOf(
            FieldNames.INVOICE_NUMBER to context.textField(
                FieldNames.INVOICE_NUMBER,
                context.index.labeled("invoice number", "invoice no", "invoice #"),
            ),
            FieldNames.ISSUER to context.textField(
                FieldNames.ISSUER,
                context.index.labeled("issuer", "issued by", "from", "seller", "vendor"),
            ),
            FieldNames.RECIPIENT to context.textField(
                FieldNames.RECIPIENT,
                context.index.labeled("bill to", "sold to", "customer", "client"),
            ),
            FieldNames.ISSUE_DATE to dates.labeled("invoice date", "issue date", "issued on")
                ?.let { context.dateField(FieldNames.ISSUE_DATE, it) },
            FieldNames.DUE_DATE to dates.labeled("due date", "payment due")
                ?.let { context.dateField(FieldNames.DUE_DATE, it) },
            FieldNames.SUBTOTAL to money.labeled("subtotal", "net amount")
                ?.let { context.amountField(FieldNames.SUBTOTAL, it) },
            FieldNames.TAX to money.labeled("tax amount", "service tax", "gst", "vat", "tax")
                ?.let { context.amountField(FieldNames.TAX, it) },
            FieldNames.TOTAL to money.labeled("total amount", "grand total", "total due", "total")
                ?.let { context.amountField(FieldNames.TOTAL, it) },
            FieldNames.PAYMENT_REFERENCE to context.textField(
                FieldNames.PAYMENT_REFERENCE,
                context.index.labeled("payment reference", "payment ref", "payment code"),
            ),
        ).forEach { (_, field) -> field?.let(fields::add) }
        return fields
    }
}
