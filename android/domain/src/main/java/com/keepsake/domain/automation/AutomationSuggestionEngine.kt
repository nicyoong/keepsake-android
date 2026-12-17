package com.keepsake.domain.automation

import java.time.LocalDate

/** Suggests rules only from referenced evidence. Approval is always a separate user action. */
object AutomationSuggestionEngine {
    private val CATEGORY_FIELDS = mapOf(
        "INSURANCE" to setOf("expiration_date", "coverage_end"),
        "CONTRACT" to setOf("renewal_date", "cancellation_deadline"),
        "INVOICE" to setOf("due_date"),
    )

    fun suggest(
        accountId: String, documentId: String, category: String,
        evidence: List<SuggestionEvidence>, existing: List<AutomationSuggestion>, now: Long,
    ): List<AutomationSuggestion> {
        val existingKeys = existing.map { it.dedupeKey }.toSet()
        val categoryCode = category.uppercase()
        return evidence.mapNotNull { item ->
            if (item.documentId != documentId) return@mapNotNull null
            val template = templateFor(categoryCode, item.fieldName) ?: return@mapNotNull null
            if (item.value.isBlank() || runCatching { LocalDate.parse(item.value) }.isFailure) return@mapNotNull null
            val key = "${template.name}:$documentId:${item.fieldId}:${item.value}"
            if (key in existingKeys) return@mapNotNull null
            AutomationSuggestion(
                id = "suggestion:$key", accountId = accountId, template = template,
                documentId = documentId, fieldId = item.fieldId, fieldName = item.fieldName, value = item.value,
                evidenceSummary = "Document $documentId field ${item.fieldName} = ${item.value} from ${item.sourceType.lowercase()}",
                uncertain = !item.confirmed || item.uncertain, dedupeKey = key, createdAt = now,
            )
        }
    }

    fun approve(suggestion: AutomationSuggestion, accountId: String, ruleId: String, now: Long): AutomationRule {
        require(suggestion.accountId == accountId) { "suggestion belongs to another account" }
        require(suggestion.status == SuggestionStatus.PENDING) { "suggestion is already decided" }
        require(suggestion.template != AutomationTemplate.MISSING_EXPIRATION) { "template cannot be approved" }
        return BuiltInAutomationTemplates.build(
            suggestion.template, accountId, ruleId, now, enabled = !suggestion.uncertain,
        )
    }

    fun dismiss(suggestion: AutomationSuggestion, accountId: String, now: Long): AutomationSuggestion {
        require(suggestion.accountId == accountId) { "suggestion belongs to another account" }
        require(suggestion.status == SuggestionStatus.PENDING) { "suggestion is already decided" }
        return suggestion.copy(status = SuggestionStatus.DISMISSED, decidedAt = now)
    }

    fun templateFor(category: String, fieldName: String): AutomationTemplate? {
        if (fieldName == "coverage_end") return AutomationTemplate.WARRANTY_EXPIRATION
        val fields = CATEGORY_FIELDS[category.uppercase()] ?: return null
        if (fieldName !in fields) return null
        return when (fieldName) {
            "expiration_date" -> AutomationTemplate.INSURANCE_EXPIRATION
            "renewal_date" -> AutomationTemplate.CONTRACT_RENEWAL
            "cancellation_deadline" -> AutomationTemplate.CONTRACT_CANCELLATION
            "due_date" -> AutomationTemplate.INVOICE_DUE
            else -> null
        }
    }
}
