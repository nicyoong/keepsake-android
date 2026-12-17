package com.keepsake.domain.assistant

/** Deterministic intent rules. No model is needed to understand a simple question. */
class IntentClassifier {
    fun classify(normalized: String): AssistantIntent {
        val words = normalized.split(" ").filter { it.isNotEmpty() }.toSet()
        val timelineTerms = listOf("expire", "expires", "expiry", "expiration", "renew", "renewal", "due", "deadline", "upcoming")
        val fieldTerms = listOf(
            "policy number", "invoice number", "premium", "provider", "issuer", "total",
            "reference", "effective date", "coverage start", "coverage end", "merchant",
            "account holder", "policy holder", "contract party", "amount", "balance", "what is the",
            "what's the", "how much is the",
        )
        return when {
            listOf("compare", "comparison", " versus ", "difference between", "differ").any(normalized::contains) ||
                words.contains("vs") -> AssistantIntent.COMPARISON

            (normalized.contains("how much") &&
                listOf("spend", "spent", "paid", "cost", "total").any(normalized::contains)) ||
                listOf("total spent", "sum of", "aggregate").any(normalized::contains) -> AssistantIntent.AGGREGATION

            listOf("when does", "when is", "when will", "when do").any(normalized::contains) ||
                normalized.contains("which") && timelineTerms.any(words::contains) ||
                (normalized.contains("soon") && timelineTerms.any(normalized::contains)) ||
                words.any { it in setOf("expire", "expires", "expiry", "expiration", "due", "deadline", "renewal", "renew") } ->
                AssistantIntent.TIMELINE_QUERY

            listOf(
                "documents related", "document related", "documents mention", "receipts mention",
                "find invoices related", "find all documents", "all receipts", "which documents",
                "documents about", "show documents related", "particular asset", "particular product",
                "particular address",
            ).any(normalized::contains) -> AssistantIntent.MULTI_DOCUMENT_REASONING

            normalized.startsWith("who is ") || normalized.startsWith("tell me about ") ||
                normalized.startsWith("what do you know about ") -> AssistantIntent.ENTITY_LOOKUP

            fieldTerms.any(normalized::contains) -> AssistantIntent.FIELD_LOOKUP

            listOf(
                "find", "show", "search", "list", "latest", "most recent", "receipt", "invoice",
                "contract", "polic", "insurance", "warrant", "document", "archive", "statement",
            ).any(normalized::contains) -> AssistantIntent.DOCUMENT_SEARCH

            listOf("what is", "what's", "define", "explain", "who invented", "how does").any(normalized::startsWith) ||
                !listOf("my ", " i ", "me ").any(normalized::contains) -> AssistantIntent.GENERAL_INFORMATION

            else -> AssistantIntent.DOCUMENT_SEARCH
        }
    }
}
