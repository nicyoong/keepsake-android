package com.keepsake.feature.library.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.feature.library.docTypeLabel
import com.keepsake.feature.library.formatDate
import com.keepsake.feature.library.formatFileSize

/** One stored document with its metadata and the file availability notice. */
@Composable
fun DocumentDetailScreen(
    state: DocumentDetailUiState,
    onBack: () -> Unit = {},
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Document", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBack) { Text("Back") }
        }
        val document = state.document
        when {
            state.isLoading -> KeepsakeLoadingIndicator(Modifier.fillMaxWidth())
            state.errorMessage != null -> Text(state.errorMessage)
            document == null -> Text("This document is no longer in your library")
            else -> {
                Text(document.title, style = MaterialTheme.typography.headlineSmall)
                DetailRow("Type", docTypeLabel(document.type))
                DetailRow("Size", formatFileSize(document.fileSize))
                if (state.tags.isNotEmpty()) {
                    DetailRow("Tags", state.tags.joinToString { it.name })
                }
                DetailRow("Added", formatDate(document.createdAt))
                if (state.isFileUnavailable) {
                    Text("The file is not available on this device")
                }
                TextButton(onClick = onDelete) { Text("Delete document") }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
