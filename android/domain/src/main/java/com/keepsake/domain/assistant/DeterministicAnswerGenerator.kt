package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.FieldLabels
import java.math.RoundingMode

/** Builds a grounded answer from retrieved evidence without calling a model. */
class DeterministicAnswerGenerator : AnswerGenerator {
    override suspend fun generate(input: GenerationInput): AssistantAnswer = build(input)

    fun build(input: GenerationInput): AssistantAnswer {
        val q = input.query
        if (q.requiresClarification) return meta(AnswerStatus.INSUFFICIENT_EVIDENCE, q.clarificationQuestion ?: "Please clarify the question.", q)
        if (q.intent == AssistantIntent.GENERAL_INFORMATION) return general(q)
        if (input.retrieval.isEmpty) return insufficient(input)
        return when {
            input.conflicts.isNotEmpty() -> conflict(input)
            q.intent == AssistantIntent.AGGREGATION -> aggregation(input)
            q.intent == AssistantIntent.COMPARISON -> comparison(input)
            else -> facts(input)
        }
    }
    private fun aggregation(input: GenerationInput): AssistantAnswer {
        val q = input.query
        val result = FinancialAggregator().aggregate(input.retrieval.items, q.parameters.dateRange, q.parameters.amount)
        if (result.isEmpty) return insufficient(input)
        val cs = CitationSet()
        val claims = mutableListOf<Claim>()
        val lines = mutableListOf<String>()
        for (total in result.totals) {
            val items = total.evidenceIds.mapNotNull { input.retrieval.item(it) }
            val ids = items.map { cs.idFor(it) }
            val shown = "${total.currency ?: ""} ${total.total.setScale(2, RoundingMode.UNNECESSARY)}".trim()
            val label = if (total.count == 1) "1 document" else "${total.count} documents"
            claims += Claim("k${claims.size + 1}", "Total is $shown across $label.", ids, AnswerConfidence.MEDIUM)
            lines += "Total is $shown across $label ${ids.joinToString(" ") { cs.marker(it) }}."
        }
        val note = if (result.hasMultipleCurrencies) "Currencies are listed separately and never added together.\n" else ""
        return AssistantAnswer("Based on your documents:\n$note" + lines.joinToString("\n"), AnswerStatus.GROUNDED, AnswerConfidence.MEDIUM, claims, cs.refs.toList(), missingInformation = missing(input), followUpSuggestions = suggestions(q))
    }
    private fun comparison(input: GenerationInput): AssistantAnswer {
        val result = DocumentComparator().compare(input.retrieval.items)
        if (!result.complete) {
            return insufficient(input).copy(missingInformation = listOf("A second document is needed for a comparison."))
        }
        val cs = CitationSet()
        val claims = mutableListOf<Claim>()
        val lines = mutableListOf<String>()
        for (row in result.rows.take(8)) {
            val ids = mutableListOf<String>(); val parts = mutableListOf<String>()
            for ((docId, title) in result.documents) {
                val item = row.byDocument[docId] ?: continue
                val cid = cs.idFor(item)
                ids += cid; parts += "$title: ${item.value ?: item.snippet} ${cs.marker(cid)}"
            }
            if (parts.isEmpty()) continue
            claims += Claim("k${claims.size + 1}", "${row.label}: ${parts.joinToString("; ")}", ids, AnswerConfidence.MEDIUM)
            lines += "${row.label}: ${parts.joinToString("; ")}"
        }
        if (claims.isEmpty()) return facts(input)
        val diff = if (result.differences.isNotEmpty()) {
            "The documents differ on: " + result.differences.joinToString(", ") { it.label } + "."
        } else "The documents agree on the compared fields."
        return AssistantAnswer("Comparison of your documents:\n" + lines.joinToString("\n") + "\n" + diff,
            AnswerStatus.GROUNDED, AnswerConfidence.MEDIUM, claims, cs.refs.toList(), followUpSuggestions = suggestions(input.query))
    }
    private fun conflict(input: GenerationInput): AssistantAnswer {
        val cs = CitationSet()
        val claims = mutableListOf<Claim>(); val lines = mutableListOf<String>(); val contradictions = mutableListOf<AnswerContradiction>()
        for (c in input.conflicts.take(3)) {
            val leftId = cs.idFor(c.left); val rightId = cs.idFor(c.right)
            val left = cs.refs.first { it.id == leftId }; val right = cs.refs.first { it.id == rightId }
            claims += Claim("k${claims.size + 1}", "${c.left.documentTitle}: ${c.left.value ?: c.left.snippet}", listOf(leftId), AnswerConfidence.MEDIUM)
            claims += Claim("k${claims.size + 1}", "${c.right.documentTitle}: ${c.right.value ?: c.right.snippet}", listOf(rightId), AnswerConfidence.MEDIUM)
            contradictions += AnswerContradiction(c.label, left, right, c.explanation)
            lines += "${c.explanation} ${cs.marker(leftId)} ${cs.marker(rightId)}"
        }
        return AssistantAnswer("Your documents disagree:\n" + lines.joinToString("\n"), AnswerStatus.CONTRADICTORY,
            AnswerConfidence.LOW, claims, cs.refs.toList(), contradictions = contradictions, followUpSuggestions = suggestions(input.query))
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
            missingInformation = missing(input), followUpSuggestions = suggestions(input.query),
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
        AssistantIntent.COMPARISON -> listOf("Show both documents", "Explain the difference")
        AssistantIntent.AGGREGATION -> listOf("Show the receipts", "Break down by document")
        else -> listOf("Search my documents", "Ask about a date")
    }
    private fun missing(input: GenerationInput): List<String> {
        val wanted = input.query.parameters.fieldNames
        if (wanted.isEmpty()) return emptyList()
        val found = input.retrieval.items.mapNotNull { it.fieldName }.toSet()
        return wanted.filterNot { it in found }.sorted().take(4).map { "No value found for ${FieldLabels[it] ?: it}." }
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
