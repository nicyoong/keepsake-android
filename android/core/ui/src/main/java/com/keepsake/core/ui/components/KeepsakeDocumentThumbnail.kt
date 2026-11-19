package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.KeepsakeShapes

/**
 * A placeholder document thumbnail. It is intentionally decorative until a
 * later milestone can render a real preview.
 */
@Composable
fun KeepsakeDocumentThumbnail(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    icon: ImageVector = KeepsakeIcons.Document,
    contentDescription: String? = null,
) {
    Surface(
        modifier = modifier.size(Dimens.ThumbnailSize),
        shape = KeepsakeShapes.small,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(Dimens.IconMd),
            )
        }
    }
}
