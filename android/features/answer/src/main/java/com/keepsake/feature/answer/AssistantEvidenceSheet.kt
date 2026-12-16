package com.keepsake.feature.answer
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.domain.assistant.CitationRef

/** Evidence detail shown before opening the full document, keeping the conversation in place. */
@Composable
fun AssistantEvidenceSheet(citation: CitationRef, onDismiss: () -> Unit, onOpenDocument: () -> Unit) {
    Surface(shape = MaterialTheme.shapes.large, tonalElevation = Dimens.ElevationLow, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(Dimens.ScreenPadding), verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Evidence", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismiss) { Text("Close") }
            }
            Text(citation.documentTitle ?: "Document", style = MaterialTheme.typography.titleMedium)
            Text(citation.pageNumber?.let { "Page $it" } ?: "Source excerpt", style = MaterialTheme.typography.labelMedium)
            Text("\"${citation.snippet}\"", style = MaterialTheme.typography.bodyMedium)
            val sourceLabel = when {
                citation.isUserConfirmed -> "Source: user confirmed field"
                citation.isInferred -> "Source: inferred relationship"
                else -> "Source: extracted document text"
            }
            Text(sourceLabel, style = MaterialTheme.typography.bodySmall)
            Text(if (citation.sourceVerified) "Verified against stored source" else "Source could not be verified", style = MaterialTheme.typography.bodySmall)
            Button(onClick = onOpenDocument, modifier = Modifier.fillMaxWidth()) { Text("Open document") }
        }
    }
}
