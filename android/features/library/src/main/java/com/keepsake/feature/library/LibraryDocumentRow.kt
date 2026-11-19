package com.keepsake.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.model.Document
import com.keepsake.core.model.IngestState
import com.keepsake.core.ui.components.KeepsakeDocumentItem
import com.keepsake.core.ui.components.KeepsakeStatusIndicator
import com.keepsake.core.ui.components.KeepsakeStatusTone

/** One list row: title, metadata and processing status. */
@Composable
internal fun LibraryDocumentRow(
    document: Document,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    KeepsakeDocumentItem(
        title = document.title,
        metadata = documentMetadata(document),
        selected = selected,
        onClick = onClick,
        onLongClick = onLongClick,
        thumbnailContentDescription = docTypeLabel(document.type),
        modifier = modifier,
        trailing = {
            KeepsakeStatusIndicator(
                label = ingestStateLabel(document.state),
                tone = statusTone(document.state),
            )
        },
    )
}

/** Type, size, import date and the original file name when it adds information. */
internal fun documentMetadata(document: Document): String {
    val parts = buildList {
        add(docTypeLabel(document.type))
        if (document.fileSize > 0) add(formatFileSize(document.fileSize))
        add(formatDate(document.createdAt))
        if (document.name != document.title) add(document.name)
    }
    return parts.joinToString(", ")
}

/** Status tone for a processing state. */
internal fun statusTone(state: IngestState): KeepsakeStatusTone = when (state) {
    IngestState.READY -> KeepsakeStatusTone.Success
    IngestState.FAILED -> KeepsakeStatusTone.Danger
    IngestState.QUEUED -> KeepsakeStatusTone.Neutral
    else -> KeepsakeStatusTone.Accent
}
