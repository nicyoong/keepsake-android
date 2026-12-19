package com.keepsake.domain.automation

import kotlinx.serialization.Serializable

@Serializable
enum class SuggestionStatus { PENDING, APPROVED, DISMISSED }

@Serializable
data class SuggestionEvidence(
    val documentId: String, val fieldId: String, val fieldName: String, val value: String,
    val confirmed: Boolean, val uncertain: Boolean, val sourceType: String = "MACHINE_EXTRACTED",
)

@Serializable
data class AutomationSuggestion(
    val id: String, val accountId: String, val template: AutomationTemplate,
    val documentId: String, val fieldId: String? = null, val fieldName: String, val value: String,
    val evidenceSummary: String, val uncertain: Boolean, val dedupeKey: String,
    val status: SuggestionStatus = SuggestionStatus.PENDING,
    val createdAt: Long, val decidedAt: Long? = null,
) {
    init {
        require(id.isNotBlank() && accountId.isNotBlank() && documentId.isNotBlank()) { "suggestion identity is required" }
        require(fieldName.isNotBlank() && value.isNotBlank() && dedupeKey.isNotBlank()) { "suggestion evidence is required" }
    }
}
