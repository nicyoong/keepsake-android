package com.keepsake.core.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.KeepsakeTheme

@Preview(name = "Feedback Light", showBackground = true, widthDp = 400, heightDp = 760)
@Composable
private fun PreviewFeedbackLight() {
    PreviewFrame(dark = false) {
        KeepsakeEmptyState(
            title = "No documents yet",
            hint = "Import a document to begin.",
            icon = KeepsakeIcons.Document,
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
        KeepsakeSnackbar(message = "Document indexed", actionLabel = "Undo", onAction = {})
    }
}

@Preview(name = "Feedback Dark", showBackground = true, widthDp = 400, heightDp = 760)
@Composable
private fun PreviewFeedbackDark() {
    PreviewFrame(dark = true) {
        KeepsakeEmptyState(title = "No documents yet", hint = "Import a document to begin.")
        KeepsakeLoadingIndicator()
        KeepsakeErrorState(message = "Could not load documents", retryLabel = "Retry", onRetry = {})
        KeepsakeSnackbar(message = "Document indexed")
    }
}

@Preview(name = "Dialog", showBackground = true, widthDp = 400, heightDp = 400)
@Composable
private fun PreviewDialog() {
    KeepsakeTheme(darkTheme = false) {
        KeepsakeConfirmationDialog(
            title = "Delete document",
            message = "This action cannot be undone.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            onConfirm = {},
            onDismiss = {},
            destructive = true,
        )
    }
}
