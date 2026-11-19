package com.keepsake.feature.library

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.model.Document
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.core.ui.components.KeepsakeDocumentThumbnail
import com.keepsake.core.ui.components.KeepsakeStatusIndicator

/** One grid card with the same information as a list row. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LibraryDocumentCard(
    document: Document,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(KeepsakeShapes.medium)
            .background(
                if (selected) KeepsakeTheme.colors.selected else MaterialTheme.colorScheme.surface,
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(Dimens.SpacingMd)
            .semantics(mergeDescendants = true) { this.selected = selected },
        verticalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            KeepsakeDocumentThumbnail(contentDescription = docTypeLabel(document.type))
            KeepsakeStatusIndicator(
                label = ingestStateLabel(document.state),
                tone = statusTone(document.state),
            )
        }
        Text(document.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
        Text(
            text = documentMetadata(document),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
