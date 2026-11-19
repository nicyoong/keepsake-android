package com.keepsake.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes

/**
 * A placeholder document thumbnail. In a later milestone this will render a
 * real preview; it is intentionally not a business feature.
 */
@Composable
fun KeepsakeDocumentThumbnail(
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val fill = if (selected) {
        Color(0xFFA88960).copy(alpha = 0.18f)
    } else {
        Color(0xFFE8E6DF).copy(alpha = 0.6f)
    }
    Box(
        modifier = modifier
            .size(Dimens.IconXl)
            .clip(KeepsakeShapes.small)
            .background(fill),
    )
}
