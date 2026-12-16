package com.keepsake.domain.assistant

sealed interface FollowUpResolution {
    data class Resolved(val query: InterpretedQuery) : FollowUpResolution
    data class Clarification(val question: String) : FollowUpResolution
}

/** Resolves document references from the last validated citations only. */
class FollowUpResolver {
    private val ordinal = Regex("\\b(first|1st|second|2nd|third|3rd)\\b")
    private val documentRefs = listOf(
        "that document", "this document", "the document", "show me the policy", "show me the document",
        "open it", "the previous invoice", "that invoice", "those receipts", "these receipts",
        "the second policy", "the first policy", "the second document", "the first document",
    )

    fun resolve(query: InterpretedQuery, context: ConversationContext): FollowUpResolution {
        val normalized = query.normalized
        val documentRef = documentRefs.any(normalized::contains)
        if (!documentRef) return FollowUpResolution.Resolved(query)
        val ids = context.lastCitedDocumentIds
        if (ids.isEmpty()) return FollowUpResolution.Clarification(clarificationFor(normalized))
        ordinal.find(normalized)?.let { match ->
            val index = when (match.groupValues[1]) {
                "first", "1st" -> 0
                "second", "2nd" -> 1
                else -> 2
            }
            val id = ids.getOrNull(index)
                ?: return FollowUpResolution.Clarification("I do not have that document in this conversation.")
            return FollowUpResolution.Resolved(documentQuery(query, listOf(id), normalized))
        }
        val target = if (normalized.contains("previous invoice")) {
            ids.lastOrNull()
        } else {
            ids.singleOrNull()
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
        normalized.contains("receipt") -> "Which receipts do you mean?"
        else -> "Which document do you mean?"
    }
}
