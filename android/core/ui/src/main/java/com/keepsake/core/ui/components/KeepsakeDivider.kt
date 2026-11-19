package com.keepsake.core.ui.components

import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.keepsake.core.ui.Dimens

/** A subtle warm divider that respects the active color scheme. */
@Composable
fun KeepsakeDivider(
    modifier: Modifier = Modifier,
    thickness: Dp = Dimens.BorderWidth,
) {
    HorizontalDivider(
        modifier = modifier,
        color = MaterialTheme.colorScheme.outlineVariant,
        thickness = thickness,
    )
}
