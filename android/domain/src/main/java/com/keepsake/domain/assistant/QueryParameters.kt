package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.FieldNames

/** Validated query parameters. Field names are limited to the extraction vocabulary. */
data class QueryParameters(
    val categories: Set<DocumentCategory> = emptySet(),
    val dateRange: DateBound? = null,
    val amount: AmountFilter? = null,
    val entityName: String? = null,
    val fieldNames: Set<String> = emptySet(),
    val searchText: String? = null,
    val latestOnly: Boolean = false,
    val documentIds: List<String> = emptyList(),
    val limit: Int = DEFAULT_LIMIT,
) {
    init {
        require(limit in 1..MAX_LIMIT) { "limit must be between 1 and $MAX_LIMIT" }
        require(entityName == null || entityName.length in 1..MAX_ENTITY) { "entity name is out of range" }
        require(fieldNames.all { it in ALLOWED_FIELDS }) { "unknown field name" }
        require(searchText == null || searchText.length <= MAX_TEXT) { "search text is too long" }
        require(documentIds.all { it.length in 1..MAX_ID }) { "document id is out of range" }
    }

    companion object {
        const val DEFAULT_LIMIT = 10
        const val MAX_LIMIT = 20
        const val MAX_ENTITY = 120
        const val MAX_TEXT = 200
        const val MAX_ID = 120
        val ALLOWED_FIELDS: Set<String> = setOf(
            FieldNames.TITLE, FieldNames.ISSUING_ORG, FieldNames.REFERENCE, FieldNames.DOCUMENT_DATE,
            FieldNames.EFFECTIVE_DATE, FieldNames.EXPIRATION_DATE, FieldNames.CONTACT, FieldNames.CURRENCY,
            FieldNames.AMOUNT, FieldNames.INVOICE_NUMBER, FieldNames.ISSUER, FieldNames.RECIPIENT,
            FieldNames.ISSUE_DATE, FieldNames.DUE_DATE, FieldNames.SUBTOTAL, FieldNames.TAX, FieldNames.TOTAL,
            FieldNames.PAYMENT_REFERENCE, FieldNames.MERCHANT, FieldNames.TRANSACTION_DATE,
            FieldNames.PAYMENT_METHOD, FieldNames.TRANSACTION_REFERENCE, FieldNames.CONTRACT_TITLE,
            FieldNames.PARTY, FieldNames.RENEWAL_DATE, FieldNames.CONTRACT_REFERENCE,
            FieldNames.MONETARY_OBLIGATION, FieldNames.INSTITUTION, FieldNames.ACCOUNT_HOLDER,
            FieldNames.PERIOD_START, FieldNames.PERIOD_END, FieldNames.OPENING_BALANCE,
            FieldNames.CLOSING_BALANCE, FieldNames.ACCOUNT_MASKED, FieldNames.PROVIDER,
            FieldNames.POLICY_NUMBER, FieldNames.POLICY_HOLDER, FieldNames.COVERAGE_START,
            FieldNames.COVERAGE_END, FieldNames.PREMIUM, FieldNames.ASSET_NAME, FieldNames.ASSET_OWNER,
            FieldNames.COVERED_ASSET,
        )
    }
}
