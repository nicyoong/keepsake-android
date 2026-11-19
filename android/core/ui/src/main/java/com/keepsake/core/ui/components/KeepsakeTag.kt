package com.keepsake.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes
import com.keepsake.core.ui.KeepsakeTheme

/** Semantic tones for tags and status labels. */
enum class KeepsakeTagTone {
    Neutral,
    Accent,
    Success,
    Warning,
    Danger,
}

/** A compact tag pill. Neutral by default; semantic tones use paired containers. */
@Composable
fun KeepsakeTag(
    label: String,
    modifier: Modifier = Modifier,
    tone: KeepsakeTagTone = KeepsakeTagTone.Neutral,
) {
    val colors = KeepsakeTheme.colors
    val background = when (tone) {
        KeepsakeTagTone.Neutral -> MaterialTheme.colorScheme.surfaceVariant
        KeepsakeTagTone.Accent -> MaterialTheme.colorScheme.primaryContainer
        KeepsakeTagTone.Success -> colors.successContainer
        KeepsakeTagTone.Warning -> colors.warningContainer
        KeepsakeTagTone.Danger -> MaterialTheme.colorScheme.errorContainer
    }
    val content = when (tone) {
        KeepsakeTagTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        KeepsakeTagTone.Accent -> MaterialTheme.colorScheme.onPrimaryContainer
        KeepsakeTagTone.Success -> colors.onSuccessContainer
        KeepsakeTagTone.Warning -> colors.onWarningContainer
        KeepsakeTagTone.Danger -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        color = background,
        contentColor = content,
        shape = KeepsakeShapes.small,
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(
                horizontal = Dimens.SpacingSm,
                vertical = Dimens.SpacingXs,
            ),
        )
    }
}
