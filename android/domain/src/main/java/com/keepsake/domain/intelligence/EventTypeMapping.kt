package com.keepsake.domain.intelligence

/** Maps a date field to its event meaning, using the document category for ambiguity. */
internal object EventTypeMapping {
    fun typeFor(category: DocumentCategory, fieldName: String): EventType? = when (fieldName) {
        FieldNames.ISSUE_DATE -> EventType.INVOICE_ISSUE
        FieldNames.DUE_DATE -> EventType.PAYMENT_DUE
        FieldNames.TRANSACTION_DATE -> EventType.TRANSACTION
        FieldNames.EFFECTIVE_DATE -> EventType.CONTRACT_EFFECTIVE
        FieldNames.EXPIRATION_DATE ->
            EventType.CONTRACT_EXPIRATION.takeIf { category == DocumentCategory.CONTRACT }
        FieldNames.RENEWAL_DATE -> EventType.RENEWAL
        FieldNames.COVERAGE_START -> EventType.COVERAGE_START
        FieldNames.COVERAGE_END -> EventType.COVERAGE_END
        FieldNames.DOCUMENT_DATE -> EventType.DOCUMENT_DATE
        else -> null
    }
}
