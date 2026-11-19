package com.keepsake.core.ui.showcase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.keepsake.core.ui.Dimens
import com.keepsake.core.ui.KeepsakeShapes
import com.keepsake.core.ui.KeepsakeTextStyles
import com.keepsake.core.ui.KeepsakeTheme

@Composable
internal fun ShowcaseTokens() {
    SectionDivider()
    SectionLabel("Typography")
    TypographyRow("Display", KeepsakeTextStyles.Display)
    TypographyRow("Headline", KeepsakeTextStyles.Headline)
    TypographyRow("Title", KeepsakeTextStyles.Title)
    TypographyRow("Body", KeepsakeTextStyles.Body)
    TypographyRow("Label", KeepsakeTextStyles.Label)
    TypographyRow("Caption", KeepsakeTextStyles.Caption)
    SectionDivider()

    SectionLabel("Color palette")
    ColorSwatches()
    SectionDivider()

    SectionLabel("Buttons")
    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm)) {
        Button(onClick = {}) { Text("Primary") }
        OutlinedButton(onClick = {}) { Text("Secondary") }
        TextButton(onClick = {}) { Text("Text") }
    }
}

@Composable
private fun TypographyRow(name: String, style: TextStyle) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingMd),
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(Dimens.TouchTargetMin),
        )
        Text(text = name, style = style)
    }
}

@Composable
private fun ColorSwatches() {
    val colors = KeepsakeTheme.colors
    val swatches = listOf(
        "Background" to MaterialTheme.colorScheme.background,
        "Surface" to MaterialTheme.colorScheme.surface,
        "Text" to colors.textPrimary,
        "Muted" to colors.textSecondary,
        "Accent" to colors.accent,
        "Border" to colors.border,
        "Selected" to colors.selected,
        "Disabled" to colors.disabled,
        "Focus" to colors.focus,
        "Success" to colors.success,
        "Warning" to colors.warning,
        "Error" to MaterialTheme.colorScheme.error,
        "Info" to colors.info,
    )
    swatches.chunked(4).forEach { row ->
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Dimens.SpacingSm),
        ) {
            row.forEach { (name, color) ->
                ColorSwatch(name = name, color = color, modifier = Modifier.weight(1f))
            }
            repeat(4 - row.size) {
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ColorSwatch(name: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(Dimens.SpacingXxxl)
                .clip(KeepsakeShapes.small)
                .background(color)
                .border(Dimens.BorderWidth, MaterialTheme.colorScheme.outlineVariant, KeepsakeShapes.small),
        )
        Text(
            text = name,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
