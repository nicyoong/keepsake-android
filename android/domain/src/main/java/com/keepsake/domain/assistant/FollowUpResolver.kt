package com.keepsake.domain.assistant

sealed interface FollowUpResolution {
    data class Resolved(val query: InterpretedQuery) : FollowUpResolution
    data class Clarification(val question: String) : FollowUpResolution
}

/** Resolves references such as that document, the second policy and that vehicle from context only. */
class FollowUpResolver {
    private val ordinal = Regex("\\b(first|1st|second|2nd|third|3rd)\\b")
    private val documentRefs = listOf(
        "that document", "this document", "the document", "show me the policy", "show me the document",
        "open it", "the previous invoice", "that invoice", "those receipts", "these receipts",
        "the second policy", "the first policy", "the second document", "the first document",
    )
    private val assetRefs = listOf("that vehicle", "that asset", "that address", "that company")

    fun resolve(query: InterpretedQuery, context: ConversationContext): FollowUpResolution {
        val normalized = query.normalized
        val documentRef = documentRefs.any(normalized::contains)
        val assetRef = assetRefs.any(normalized::contains)
        val compareRef = normalized.contains("compare it") || normalized.contains("another policy") ||
            normalized.contains("other policy")
        if (!documentRef && !assetRef && !compareRef) return FollowUpResolution.Resolved(query)
        if (context.lastCitedDocumentIds.isEmpty() && context.lastSearchText == null) {
            return FollowUpResolution.Clarification(clarificationFor(normalized))
        }
        ordinal.find(normalized)?.let { match ->
            val index = when (match.groupValues[1]) {
                "first", "1st" -> 0
                "second", "2nd" -> 1
                else -> 2
            }
            val id = context.lastCitedDocumentIds.getOrNull(index)
                ?: return FollowUpResolution.Clarification("I do not have that document in this conversation.")
            return FollowUpResolution.Resolved(documentQuery(query, listOf(id), normalized))
        }
        if (compareRef) {
            val id = context.lastCitedDocumentIds.lastOrNull()
                ?: return FollowUpResolution.Clarification("Which document should I compare?")
            return FollowUpResolution.Resolved(
                query.copy(
                    intent = AssistantIntent.COMPARISON,
                    parameters = query.parameters.copy(
                        documentIds = listOf(id),
                        categories = query.parameters.categories + context.lastCategories,
                    ),
                ),
            )
        }
        if (assetRef) {
            val text = context.lastSearchText
            if (text == null && context.lastCitedDocumentIds.isEmpty()) {
                return FollowUpResolution.Clarification(clarificationFor(normalized))
            }
            return FollowUpResolution.Resolved(
                query.copy(
                    intent = AssistantIntent.DOCUMENT_SEARCH,
                    parameters = query.parameters.copy(
                        searchText = text,
                        documentIds = context.lastCitedDocumentIds.take(1),
                    ),
                ),
            )
        }
        val ids = context.lastCitedDocumentIds
        if (ids.isEmpty()) return FollowUpResolution.Clarification(clarificationFor(normalized))
        val target = when {
            normalized.contains("previous invoice") -> ids.lastOrNull()
            else -> ids.singleOrNull()
        } ?: return FollowUpResolution.Clarification("Which document do you mean?")
        return FollowUpResolution.Resolved(documentQuery(query, listOf(target), normalized))
    }

    private fun documentQuery(query: InterpretedQuery, ids: List<String>, normalized: String) =
        query.copy(
            intent = AssistantIntent.DOCUMENT_SEARCH,
            parameters = QueryParameters(
                categories = QueryVocabulary.categories(normalized),
                documentIds = ids,
                limit = query.parameters.limit,
            ),
        )

    private fun clarificationFor(normalized: String): String = when {
        normalized.contains("vehicle") -> "Which vehicle do you mean?"
        normalized.contains("asset") -> "Which asset do you mean?"
        normalized.contains("address") -> "Which address do you mean?"
        normalized.contains("company") -> "Which company do you mean?"
        normalized.contains("receipt") -> "Which receipts do you mean?"
        normalized.contains("compare") -> "Which document should I compare?"
        else -> "Which document do you mean?"
    }
}
