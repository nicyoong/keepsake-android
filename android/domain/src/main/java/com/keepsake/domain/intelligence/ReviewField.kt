package com.keepsake.domain.intelligence

/**
 * Applies one user decision to one field. An edit requires a non blank value; other
 * actions keep the machine value as evidence but change its review state.
 */
class ReviewField(
    private val repository: IntelligenceReviewRepository,
    private val now: () -> Long = System::currentTimeMillis,
) {
    suspend fun confirm(documentId: String, fieldId: String): Boolean =
        repository.reviewField(documentId, fieldId, FieldAction.CONFIRM, at = now())

    suspend fun edit(documentId: String, fieldId: String, value: String): Boolean {
        if (value.isBlank()) return false
        return repository.reviewField(documentId, fieldId, FieldAction.EDIT, value.trim(), now())
    }

    suspend fun reject(documentId: String, fieldId: String): Boolean =
        repository.reviewField(documentId, fieldId, FieldAction.REJECT, at = now())

    suspend fun markUncertain(documentId: String, fieldId: String): Boolean =
        repository.reviewField(documentId, fieldId, FieldAction.UNCERTAIN, at = now())
}
