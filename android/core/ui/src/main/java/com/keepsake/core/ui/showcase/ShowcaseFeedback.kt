package com.keepsake.core.ui.showcase

import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.keepsake.core.ui.components.KeepsakeConfirmationDialog
import com.keepsake.core.ui.components.KeepsakeEmptyState
import com.keepsake.core.ui.components.KeepsakeErrorState
import com.keepsake.core.ui.components.KeepsakeLoadingIndicator
import com.keepsake.core.ui.components.KeepsakeSnackbar

@Composable
internal fun ShowcaseFeedback() {
    SectionDivider()
    SectionLabel("Feedback")
    var showDialog by rememberSaveable { mutableStateOf(false) }
    Button(onClick = { showDialog = true }) {
        Text("Open confirmation dialog")
    }
    if (showDialog) {
        KeepsakeConfirmationDialog(
            title = "Delete document",
            message = "This action cannot be undone.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            onConfirm = { showDialog = false },
            onDismiss = { showDialog = false },
            destructive = true,
        )
    }
    KeepsakeSnackbar(
        message = "Document indexed",
        actionLabel = "Undo",
        onAction = {},
    )
    SectionDivider()

    SectionLabel("States")
    KeepsakeEmptyState(
        title = "No documents yet",
        hint = "Import a document to begin.",
        actionLabel = "Import",
        onAction = {},
    )
    KeepsakeLoadingIndicator(label = "Loading documents")
    KeepsakeErrorState(
        title = "Could not load documents",
        message = "Check storage access and try again.",
        retryLabel = "Retry",
        onRetry = {},
    )
}
