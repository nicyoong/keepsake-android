package com.keepsake.core.ui.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.core.ui.components.KeepsakeFilterChip

/**
 * Developer-only showcase. It demonstrates every token and component in both
 * themes. It is not a production screen.
 */
@Composable
fun DesignSystemShowcase(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = false,
) {
    var dark by rememberSaveable(darkTheme) { mutableStateOf(darkTheme) }
    KeepsakeTheme(darkTheme = dark) {
        Surface(
            modifier = modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(
                        horizontal = Dimens.ScreenPaddingHorizontal,
                        vertical = Dimens.ScreenPaddingVertical,
                    ),
                verticalArrangement = Arrangement.spacedBy(Dimens.SpacingXs),
            ) {
                Text("Keepsake design system", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Internal reference. Toggle themes to verify semantic tokens.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
                    KeepsakeFilterChip(
                        label = "Light",
                        selected = !dark,
                        onClick = { dark = false },
                    )
                    KeepsakeFilterChip(
                        label = "Dark",
                        selected = dark,
                        onClick = { dark = true },
                    )
                }
                ShowcaseTokens()
                ShowcaseInputs()
                ShowcaseContent()
                ShowcaseFeedback()
                Spacer(Modifier.height(Dimens.SectionGap))
            }
        }
    }
}

@Preview(name = "Showcase Light", showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun DesignSystemShowcaseLightPreview() {
    DesignSystemShowcase(darkTheme = false)
}

@Preview(name = "Showcase Dark", showBackground = true, widthDp = 400, heightDp = 900)
@Composable
private fun DesignSystemShowcaseDarkPreview() {
    DesignSystemShowcase(darkTheme = true)
}
