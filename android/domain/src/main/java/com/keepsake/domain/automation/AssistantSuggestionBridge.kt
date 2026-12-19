package com.keepsake.domain.automation

import com.keepsake.domain.assistant.EvidenceItem
import com.keepsake.domain.assistant.EvidenceKind
import com.keepsake.domain.assistant.EvidenceSourceType

/** Converts verified assistant evidence into suggestion inputs without activating rules. */
object AssistantSuggestionBridge {
    fun suggestionsFromEvidence(
        accountId: String, evidence: List<EvidenceItem>,
        existing: List<AutomationSuggestion>, now: Long,
    ): List<AutomationSuggestion> =
        evidence.filter { it.kind == EvidenceKind.FIELD && it.fieldName != null }
            .groupBy { it.documentId }
            .flatMap { (documentId, items) ->
                val category = items.firstNotNullOfOrNull { it.category?.name } ?: "UNKNOWN"
                val inputs = items.map { item ->
                    SuggestionEvidence(
                        documentId = documentId, fieldId = item.fieldId ?: item.id,
                        fieldName = item.fieldName ?: "",
                        value = item.normalizedValue ?: item.value ?: item.date?.toString().orEmpty(),
                        confirmed = item.isUserConfirmed && item.verified,
                        uncertain = !item.verified || item.sourceType != EvidenceSourceType.USER_CONFIRMED,
                        sourceType = item.sourceType.name,
                    )
                }
                AutomationSuggestionEngine.suggest(accountId, documentId, category, inputs, existing, now)
            }
}
