package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.FieldLabels

/** Builds a grounded answer from retrieved evidence without calling a model. */
class DeterministicAnswerGenerator : AnswerGenerator {
    override suspend fun generate(input: GenerationInput): AssistantAnswer = build(input)

    fun build(input: GenerationInput): AssistantAnswer {
        val q = input.query
        if (q.requiresClarification) return meta(AnswerStatus.INSUFFICIENT_EVIDENCE, q.clarificationQuestion ?: "Please clarify the question.", q)
        if (q.intent == AssistantIntent.GENERAL_INFORMATION) return general(q)
        if (input.retrieval.isEmpty) return insufficient(input)
        return facts(input)
    }
    private fun facts(input: GenerationInput): AssistantAnswer {
        val cs = CitationSet()
        val items = input.retrieval.items.filter { it.kind != EvidenceKind.RECONCILIATION_CONFLICT }
            .distinctBy { "${it.documentId}|${it.fieldName}|${it.value ?: it.date ?: it.snippet.take(80)}" }.take(4)
        if (items.isEmpty()) return insufficient(input)
        val claims = mutableListOf<Claim>()
        val lines = mutableListOf<String>()
        for (item in items) {
            val cid = cs.idFor(item)
            val claim = claimFor(item)
            claims += Claim("k${claims.size + 1}", claim, listOf(cid), confidenceFor(item))
            lines += "$claim ${cs.marker(cid)}. ${item.documentTitle}, ${EvidenceCitations.describeSource(item)}."
        }
        val high = claims.all { it.confidence == AnswerConfidence.HIGH }
        return AssistantAnswer(
            "Based on your documents:\n" + lines.joinToString("\n"),
            AnswerStatus.GROUNDED, if (high) AnswerConfidence.HIGH else AnswerConfidence.MEDIUM, claims, cs.refs.toList(),
        )
    }
    private fun general(query: InterpretedQuery) = meta(
        AnswerStatus.GENERAL_INFORMATION,
        "I answer from your documents only. I cannot answer general questions without a configured AI provider. " +
            "General knowledge answers are never based on your documents.", query,
    )
    private fun insufficient(input: GenerationInput) = meta(
        AnswerStatus.INSUFFICIENT_EVIDENCE,
        "I could not find enough evidence in your documents to answer this question.", input.query,
    ).copy(missingInformation = listOf("No matching document evidence was found.") + input.retrieval.gaps)
    private fun meta(status: AnswerStatus, text: String, query: InterpretedQuery) =
        AssistantAnswer(text, status, AnswerConfidence.LOW, followUpSuggestions = suggestions(query))
    private fun suggestions(query: InterpretedQuery): List<String> = when (query.intent) {
        AssistantIntent.FIELD_LOOKUP, AssistantIntent.TIMELINE_QUERY -> listOf("Show me the document", "Compare with another document")
        else -> listOf("Search my documents", "Ask about a date")
    }
    private fun claimFor(item: EvidenceItem): String {
        val label = item.fieldName?.let { FieldLabels[it] } ?: when (item.kind) {
            EvidenceKind.TIMELINE_EVENT -> "Event"
            EvidenceKind.DOCUMENT_SNAPSHOT -> "Document"
            else -> null
        }
        val value = item.value ?: item.date?.toString()
        return when {
            label != null && value != null -> "$label is $value"
            item.kind == EvidenceKind.DOCUMENT_SNAPSHOT -> "${item.documentTitle} is in your archive"
            else -> "${item.documentTitle} contains: ${item.snippet.take(140)}"
        }
    }
    private fun confidenceFor(item: EvidenceItem) =
        if (item.isUserConfirmed || item.confidence == Confidence.HIGH) AnswerConfidence.HIGH else AnswerConfidence.MEDIUM
}
