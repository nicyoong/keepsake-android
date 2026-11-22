package com.keepsake.core.database
import com.keepsake.domain.intelligence.DocumentCategory
import com.keepsake.domain.intelligence.FieldAction
import com.keepsake.domain.intelligence.IntelligenceReviewRepository
import com.keepsake.domain.intelligence.ReviewStatus
import com.keepsake.domain.search.DocumentIndexer
import com.keepsake.domain.search.NoDocumentIndexer
import javax.inject.Inject
import javax.inject.Singleton
@Singleton
class RoomIntelligenceReviewRepository @Inject constructor(
    private val analyses: DocumentAnalysisDao,
    private val fields: ExtractedFieldDao,
    private val index: DocumentIndexer = NoDocumentIndexer,
) : IntelligenceReviewRepository {
    override suspend fun reviewField(
        documentId: String,
        fieldId: String,
        action: FieldAction,
        value: String?,
        at: Long,
    ): Boolean {
        val field = fields.byId(fieldId) ?: return false
        if (field.documentId != documentId) return false
        val changed = if (action == FieldAction.EDIT) {
            val edited = value?.trim().orEmpty()
            if (edited.isEmpty()) return false
            fields.updateValue(fieldId, ReviewStatus.EDITED.name, edited, edited, at)
        } else {
            fields.updateStatus(fieldId, action.status().name, at)
        }
        if (changed > 0) index.reindex(documentId)
        return changed > 0
    }
    override suspend fun correctCategory(
        documentId: String,
        category: DocumentCategory,
        at: Long,
    ): Boolean {
        val changed = analyses.updateCategory(
            documentId,
            category.name,
            ReviewStatus.CONFIRMED.name,
            at,
        ) > 0
        if (changed) index.reindex(documentId)
        return changed
    }
    private fun FieldAction.status(): ReviewStatus = when (this) {
        FieldAction.CONFIRM -> ReviewStatus.CONFIRMED
        FieldAction.EDIT -> ReviewStatus.EDITED
        FieldAction.REJECT -> ReviewStatus.REJECTED
        FieldAction.UNCERTAIN -> ReviewStatus.UNCERTAIN
    }
}
