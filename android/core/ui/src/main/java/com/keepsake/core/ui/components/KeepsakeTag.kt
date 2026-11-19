package com.keepsake.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.keepsake.core.ui.KeepsakeShapes

/**
 * A compact tag pill. Neutral variant by default; callers may tint it for
 * semantic states.
 */
@Composable
fun KeepsakeTag(
    label: String,
    modifier: Modifier = Modifier,
    semantic: Boolean = false,
) {
    val bg = if (semantic) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    }
    val fg = if (semantic) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Text(
        text = label,
        modifier = modifier
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .background(bg, RoundedCornerShape(8.dp)),
        style = MaterialTheme.typography.labelSmall,
        color = fg,
    )
}
