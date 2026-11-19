package com.keepsake.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeTheme

/** Semantic status tones. */
enum class KeepsakeStatusTone {
    Neutral,
    Accent,
    Success,
    Warning,
    Danger,
    Info,
}

/** A colored dot paired with a status label. */
@Composable
fun KeepsakeStatusIndicator(
    label: String,
    modifier: Modifier = Modifier,
    tone: KeepsakeStatusTone = KeepsakeStatusTone.Accent,
    color: Color? = null,
) {
    val colors = KeepsakeTheme.colors
    val dotColor = color ?: when (tone) {
        KeepsakeStatusTone.Neutral -> MaterialTheme.colorScheme.onSurfaceVariant
        KeepsakeStatusTone.Accent -> colors.accent
        KeepsakeStatusTone.Success -> colors.success
        KeepsakeStatusTone.Warning -> colors.warning
        KeepsakeStatusTone.Danger -> MaterialTheme.colorScheme.error
        KeepsakeStatusTone.Info -> colors.info
    }

    Row(
        modifier = modifier.semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
    ) {
        Box(
            modifier = Modifier
                .size(Dimens.StatusDot)
                .background(dotColor, CircleShape),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
