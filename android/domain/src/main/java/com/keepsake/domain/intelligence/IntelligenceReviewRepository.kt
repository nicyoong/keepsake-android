package com.keepsake.domain.intelligence

/** A review action the user can apply to one extracted field. */
enum class FieldAction { CONFIRM, EDIT, REJECT, UNCERTAIN }

/** Stores user decisions about extracted fields and the document category. */
interface IntelligenceReviewRepository {
    suspend fun reviewField(
        documentId: String,
        fieldId: String,
        action: FieldAction,
        value: String? = null,
        at: Long,
    ): Boolean

    suspend fun correctCategory(
        documentId: String,
        category: DocumentCategory,
        at: Long,
    ): Boolean
}
