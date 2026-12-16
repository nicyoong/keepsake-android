package com.keepsake.domain.assistant

import com.keepsake.domain.intelligence.DocumentCategory

/** User controlled AI processing policy. Remote processing is off by default. */
data class AiProcessingPolicy(
    val allowRemoteProcessing: Boolean = false,
    val providerId: String = "local",
    val retentionDays: Int = 30,
    val excludedDocumentIds: Set<String> = emptySet(),
    val sensitiveCategories: Set<DocumentCategory> = setOf(
        DocumentCategory.IDENTITY, DocumentCategory.MEDICAL, DocumentCategory.FINANCIAL_STATEMENT,
    ),
) {
    init {
        require(providerId.isNotBlank() && providerId.length <= 60) { "provider id is invalid" }
        require(retentionDays in 0..3650) { "retention must be between 0 and 3650 days" }
    }

    fun allows(documentId: String, category: DocumentCategory?): Boolean =
        documentId !in excludedDocumentIds && (category == null || category !in sensitiveCategories)

    val disclosure: String
        get() = if (allowRemoteProcessing) {
            "Selected document snippets may be sent to $providerId. This is not end to end encrypted."
        } else {
            "Document content stays on this device and is not sent to any provider."
        }
}

interface AssistantPolicyRepository {
    suspend fun get(accountId: String): AiProcessingPolicy
    suspend fun save(accountId: String, policy: AiProcessingPolicy)
}

/** Applies the user policy to evidence before retrieval results reach generation or a provider. */
class PolicyGuard(private val repository: AssistantPolicyRepository) {
    suspend fun policy(accountId: String): AiProcessingPolicy = repository.get(accountId)

    suspend fun filter(accountId: String, items: List<EvidenceItem>): List<EvidenceItem> {
        val policy = repository.get(accountId)
        return items.filter { policy.allows(it.documentId, it.category) }
    }

    suspend fun canUseRemote(accountId: String, providerId: String): Boolean {
        val policy = repository.get(accountId)
        return policy.allowRemoteProcessing && policy.providerId == providerId
    }
}
