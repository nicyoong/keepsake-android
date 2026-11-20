package com.keepsake.feature.ingest.importer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.Dimens

/** Shows a row per selected file and one action for cancelling or closing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheet(
    state: ImportUiState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasItems) return
    ModalBottomSheet(onDismissRequest = onDismiss, modifier = modifier) {
        ImportSheetContent(state = state, onCancel = onCancel, onDismiss = onDismiss)
    }
}

/** The sheet body, kept separate so it can be rendered without the modal shell. */
@Composable
fun ImportSheetContent(
    state: ImportUiState,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(Dimens.ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
    ) {
        Text(
            text = if (state.isRunning) "Importing documents" else "Import finished",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.semantics { heading() },
        )
        state.items.forEach { item -> ImportRow(item) }
        TextButton(
            onClick = if (state.isRunning) onCancel else onDismiss,
            modifier = Modifier.align(Alignment.End),
        ) {
            Text(if (state.isRunning) "Cancel" else "Done")
        }
    }
}

@Composable
private fun ImportRow(item: ImportItem) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = item.status.label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.status == ImportStatus.RUNNING) {
            val fraction = item.fraction
            if (fraction == null) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            } else {
                LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
            }
        }
        item.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal val ImportStatus.label: String
    get() = when (this) {
        ImportStatus.QUEUED -> "Waiting"
        ImportStatus.RUNNING -> "Importing"
        ImportStatus.IMPORTED -> "Imported"
        ImportStatus.DUPLICATE -> "Already saved"
        ImportStatus.FAILED -> "Failed"
        ImportStatus.CANCELLED -> "Cancelled"
    }

/** Asks which kind of file to pick. Both actions use the system document picker. */
@Composable
fun ImportSourceDialog(
    onPickPdf: () -> Unit,
    onPickImages: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Import documents") },
        text = { Text("Choose a PDF or an image. Nothing leaves this device.") },
        confirmButton = {
            TextButton(onClick = onPickPdf) { Text("PDF documents") }
        },
        dismissButton = {
            TextButton(onClick = onPickImages) { Text("Images") }
        },
    )
}
