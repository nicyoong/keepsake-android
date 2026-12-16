package com.keepsake.feature.library.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.intelligence.FieldReference
import com.keepsake.domain.intelligence.ReconciliationFinding
import com.keepsake.domain.intelligence.ReconciliationKind

/** Cross document findings for one document. Both values stay visible; nothing is corrected. */
@Composable
fun DocumentReconciliationSection(
    findings: List<ReconciliationFinding>,
    titles: Map<String, String>,
    currentDocumentId: String,
    errorMessage: String? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs)) {
        Text("Related findings", style = MaterialTheme.typography.titleMedium)
        when {
            errorMessage != null -> Text(errorMessage)
            findings.isEmpty() -> Text(
                "No shared identifiers or conflicting values with other analyzed documents.",
            )
        }
        findings.forEach { finding ->
            Text(findingKindLabel(finding.kind), style = MaterialTheme.typography.labelLarge)
            Text(finding.message, style = MaterialTheme.typography.bodyMedium)
            FindingSide(finding.left, sideLabel(finding.left, titles, currentDocumentId))
            FindingSide(finding.right, sideLabel(finding.right, titles, currentDocumentId))
        }
    }
}

@Composable
private fun FindingSide(side: FieldReference, documentLabel: String) {
    val currency = side.currency?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
    Text("${side.label}: ${side.value}$currency ($documentLabel)")
}

private fun sideLabel(
    side: FieldReference,
    titles: Map<String, String>,
    currentDocumentId: String,
): String = when {
    side.documentId == currentDocumentId -> "this document"
    titles[side.documentId] != null -> titles.getValue(side.documentId)
    else -> "another document"
}

private fun findingKindLabel(kind: ReconciliationKind): String = when (kind) {
    ReconciliationKind.SHARED_IDENTIFIER -> "Shared identifier"
    ReconciliationKind.CONFLICTING_AMOUNT -> "Conflicting amount"
    ReconciliationKind.CONFLICTING_DATE -> "Conflicting date"
}
