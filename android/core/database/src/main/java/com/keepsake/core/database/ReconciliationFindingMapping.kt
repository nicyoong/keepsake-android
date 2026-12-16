package com.keepsake.core.database

import com.keepsake.domain.intelligence.FieldLabels
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.IssueSeverity
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind

internal fun ReconciliationFinding.toEntity(at: Long) = ReconciliationFindingEntity(
    id = id,
    kind = kind.name,
    fieldName = fieldName,
    message = message,
    leftDocumentId = left.documentId,
    leftFieldId = left.fieldId,
    leftValue = left.value,
    leftCurrency = left.currency,
    rightDocumentId = right.documentId,
    rightFieldId = right.fieldId,
    rightValue = right.value,
    rightCurrency = right.currency,
    createdAt = at,
)

internal fun ReconciliationFindingEntity.toDomain() = ReconciliationFinding(
    kind = kindOf(kind),
    severity = severityOf(kindOf(kind)),
    fieldName = fieldName,
    message = message,
    left = side(leftDocumentId, leftFieldId, leftValue, leftCurrency),
    right = side(rightDocumentId, rightFieldId, rightValue, rightCurrency),
)

private fun ReconciliationFindingEntity.side(
    documentId: String,
    fieldId: String,
    value: String,
    currency: String?,
) = FieldReference(documentId, fieldId, fieldName, FieldLabels[fieldName] ?: fieldName, value, currency)

private fun kindOf(value: String): ReconciliationKind =
    ReconciliationKind.entries.firstOrNull { it.name == value }
        ?: ReconciliationKind.SHARED_IDENTIFIER

/** A shared identifier is information, every conflict needs a person to decide. */
private fun severityOf(kind: ReconciliationKind): IssueSeverity =
    if (kind == ReconciliationKind.SHARED_IDENTIFIER) IssueSeverity.INFO else IssueSeverity.REVIEW
