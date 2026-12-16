package com.keepsake.domain.assistant

/** Maps a typed intent to an explicit retrieval plan. No model is required. */
class RetrievalPlanner {
    fun plan(query: InterpretedQuery): RetrievalPlan {
        val params = query.parameters
        val normalized = query.normalized
        val strategies = LinkedHashSet<RetrievalStrategy>()
        val rationale = when (query.intent) {
            AssistantIntent.TIMELINE_QUERY -> {
                strategies += listOf(RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.TIMELINE, RetrievalStrategy.RECONCILIATION)
                "Timeline questions read structured fields, timeline events and conflicts"
            }
            AssistantIntent.FIELD_LOOKUP -> {
                strategies += listOf(RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.RECONCILIATION)
                "Field questions prioritize structured extracted fields and conflicts"
            }
            AssistantIntent.AGGREGATION -> {
                strategies += RetrievalStrategy.STRUCTURED_FIELDS
                "Spending questions use structured financial fields"
            }
            AssistantIntent.COMPARISON -> {
                strategies += listOf(RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.RECONCILIATION, RetrievalStrategy.KEYWORD_SEARCH)
                "Comparison questions compare structured fields of both documents"
            }
            AssistantIntent.ENTITY_LOOKUP -> {
                strategies += listOf(RetrievalStrategy.ENTITY_GRAPH, RetrievalStrategy.STRUCTURED_FIELDS)
                "Entity questions use the knowledge graph and extracted fields"
            }
            AssistantIntent.MULTI_DOCUMENT_REASONING -> {
                strategies += listOf(RetrievalStrategy.ENTITY_GRAPH, RetrievalStrategy.STRUCTURED_FIELDS, RetrievalStrategy.KEYWORD_SEARCH)
                "Multi document questions combine graph, field and text evidence"
            }
            AssistantIntent.DOCUMENT_SEARCH -> {
                if (params.searchText != null || params.entityName != null) {
                    strategies += listOf(RetrievalStrategy.KEYWORD_SEARCH, RetrievalStrategy.SEMANTIC_SEARCH)
                }
                if (params.categories.isNotEmpty() || params.fieldNames.isNotEmpty()) {
                    strategies += RetrievalStrategy.STRUCTURED_FIELDS
                }
                if (params.entityName != null) strategies += RetrievalStrategy.ENTITY_GRAPH
                "Document search combines keyword, semantic and structured filters"
            }
            AssistantIntent.GENERAL_INFORMATION -> "General questions use no personal retrieval"
        }
        if (listOf("clause", "section", "wording", "says", "paragraph").any(normalized::contains)) {
            strategies += listOf(RetrievalStrategy.KEYWORD_SEARCH, RetrievalStrategy.SEMANTIC_SEARCH)
        }
        if (params.dateRange != null && query.intent != AssistantIntent.GENERAL_INFORMATION && query.intent != AssistantIntent.AGGREGATION) {
            strategies += RetrievalStrategy.TIMELINE
        }
        return RetrievalPlan(
            intent = query.intent,
            strategies = strategies.toList(),
            parameters = params,
            rationale = rationale,
            limit = params.limit.coerceAtMost(RetrievalPlan.MAX_LIMIT),
        )
    }
}
