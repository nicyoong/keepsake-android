package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.FieldNames

object QueryVocabulary {
    private val CATEGORY_TERMS: List<Pair<String, DocumentCategory>> = listOf(
        "financial statement" to DocumentCategory.FINANCIAL_STATEMENT,
        "bank statement" to DocumentCategory.BANK_STATEMENT,
        "insurance" to DocumentCategory.INSURANCE,
        "policies" to DocumentCategory.INSURANCE,
        "policy" to DocumentCategory.INSURANCE,
        "invoice" to DocumentCategory.INVOICE,
        "receipt" to DocumentCategory.RECEIPT,
        "contract" to DocumentCategory.CONTRACT,
        "tax" to DocumentCategory.TAX,
        "medical" to DocumentCategory.MEDICAL,
        "passport" to DocumentCategory.IDENTITY,
        "identity" to DocumentCategory.IDENTITY,
        "report" to DocumentCategory.REPORT,
        "letter" to DocumentCategory.LETTER,
    )
    private val FIELD_TERMS: List<Pair<String, List<String>>> = listOf(
        "policy number" to listOf(FieldNames.POLICY_NUMBER),
        "invoice number" to listOf(FieldNames.INVOICE_NUMBER),
        "contract reference" to listOf(FieldNames.CONTRACT_REFERENCE),
        "reference" to listOf(FieldNames.REFERENCE),
        "expiration" to listOf(FieldNames.EXPIRATION_DATE, FieldNames.COVERAGE_END),
        "expir" to listOf(FieldNames.EXPIRATION_DATE, FieldNames.COVERAGE_END),
        "renewal" to listOf(FieldNames.RENEWAL_DATE),
        "premium" to listOf(FieldNames.PREMIUM),
        "coverage start" to listOf(FieldNames.COVERAGE_START),
        "coverage" to listOf(FieldNames.COVERAGE_START, FieldNames.COVERAGE_END),
        "effective" to listOf(FieldNames.EFFECTIVE_DATE),
        "subtotal" to listOf(FieldNames.SUBTOTAL),
        "tax" to listOf(FieldNames.TAX),
        "due" to listOf(FieldNames.DUE_DATE),
        "issue" to listOf(FieldNames.ISSUE_DATE, FieldNames.DOCUMENT_DATE),
        "merchant" to listOf(FieldNames.MERCHANT),
        "provider" to listOf(FieldNames.PROVIDER, FieldNames.ISSUING_ORG),
        "issuer" to listOf(FieldNames.ISSUER),
        "account holder" to listOf(FieldNames.ACCOUNT_HOLDER),
        "policy holder" to listOf(FieldNames.POLICY_HOLDER),
        "balance" to listOf(FieldNames.CLOSING_BALANCE, FieldNames.OPENING_BALANCE),
        "party" to listOf(FieldNames.PARTY),
        "asset" to listOf(FieldNames.ASSET_NAME, FieldNames.COVERED_ASSET),
        "total" to listOf(FieldNames.TOTAL, FieldNames.AMOUNT),
        "amount" to listOf(FieldNames.TOTAL, FieldNames.AMOUNT, FieldNames.PREMIUM, FieldNames.MONETARY_OBLIGATION),
    )
    private val NOISE = setOf(
        "find", "show", "me", "my", "our", "the", "a", "an", "of", "for", "on", "in", "to",
        "from", "about", "related", "mention", "mentions", "mentioning", "particular", "specific",
        "all", "any", "what", "which", "who", "when", "does", "do", "did", "is", "are", "was",
        "were", "have", "has", "had", "how", "much", "many", "i", "you", "currently", "soon",
        "latest", "most", "recent", "compare", "comparison", "versus", "vs", "difference",
        "between", "two", "sum", "spend", "spent", "paid", "cost", "last", "this", "next",
        "year", "month", "days", "day", "today", "upcoming", "and", "or", "with", "at", "by",
        "that", "those", "these", "previous", "expire", "expires", "expiry", "due", "documents", "document",
    )
    private val WORD_NOISE: Set<String> = CATEGORY_TERMS.flatMap { (term, _) -> term.split(" ") }.toSet() +
        FIELD_TERMS.flatMap { (term, _) -> term.split(" ") }.toSet() + NOISE +
        listOf("expiring", "expiration", "renewal", "invoices", "receipts", "contracts", "policies")

    fun categories(normalized: String): Set<DocumentCategory> =
        CATEGORY_TERMS.filter { normalized.contains(it.first) }.mapTo(LinkedHashSet()) { it.second } // keep order

    fun fields(normalized: String): Set<String> =
        FIELD_TERMS.filter { normalized.contains(it.first) }
            .flatMapTo(LinkedHashSet()) { it.second }

    fun searchText(normalized: String): String? {
        val words = normalized.split(Regex("[^a-z0-9]+")).filter { it.length >= 2 }
        return words.filterNot { it in WORD_NOISE || it.toLongOrNull() != null }
            .joinToString(" ").takeIf { it.isNotBlank() }
    }
}
