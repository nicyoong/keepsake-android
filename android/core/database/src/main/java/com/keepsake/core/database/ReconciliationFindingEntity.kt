package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One cross document finding. Both sides keep their value and field id, so no side is correct.
 */
@Entity(
    tableName = "reconciliation_findings",
    foreignKeys = [
        ForeignKey(
            DocumentEntity::class, ["id"], ["leftDocumentId"], onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            DocumentEntity::class, ["id"], ["rightDocumentId"], onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("leftDocumentId"), Index("rightDocumentId")],
)
data class ReconciliationFindingEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val fieldName: String,
    val message: String,
    val leftDocumentId: String,
    val leftFieldId: String,
    val leftValue: String,
    val leftCurrency: String?,
    val rightDocumentId: String,
    val rightFieldId: String,
    val rightValue: String,
    val rightCurrency: String?,
    val createdAt: Long,
)
