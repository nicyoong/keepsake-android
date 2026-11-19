package com.keepsake.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeTheme

/**
 * A document list row: thumbnail, title, metadata, and an optional trailing
 * slot. Click handling is caller-owned and only added when [onClick] is set.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeepsakeDocumentItem(
    title: String,
    metadata: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    thumbnailContentDescription: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickModifier = if (onClick != null || onLongClick != null) {
        Modifier.combinedClickable(
            role = Role.Button,
            onLongClick = onLongClick,
            onClick = onClick ?: {},
        )
    } else {
        Modifier
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                if (selected) KeepsakeTheme.colors.selected else Color.Transparent,
            )
            .then(clickModifier)
            .padding(vertical = Dimens.SpacingSm)
            .heightIn(min = Dimens.TouchTargetMin)
            .semantics(mergeDescendants = true) {
                this.selected = selected
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KeepsakeDocumentThumbnail(
            selected = selected,
            contentDescription = thumbnailContentDescription,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = Dimens.ComponentGap),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = metadata,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailing != null) {
            Column(
                modifier = Modifier.padding(start = Dimens.ComponentGap),
                horizontalAlignment = Alignment.End,
            ) {
                trailing()
            }
        }
    }
}
