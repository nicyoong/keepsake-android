package com.keepsake.core.ui.showcase

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.components.KeepsakeDivider
import com.keepsake.core.ui.components.KeepsakeSectionHeader

@Composable
internal fun SectionDivider() {
    Spacer(Modifier.height(Dimens.SpacingMd))
    KeepsakeDivider()
    Spacer(Modifier.height(Dimens.SpacingMd))
}

@Composable
internal fun SectionLabel(text: String) {
    KeepsakeSectionHeader(title = text)
    Spacer(Modifier.height(Dimens.SpacingXs))
}
