package com.keepsake.core.ui

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class KeepsakeColorContrastTest {

    @Test
    fun lightThemeTextPairsMeetAaContrast() {
        assertAaContrast(
            KeepsakeLightColorScheme.onBackground to KeepsakeLightColorScheme.background,
            KeepsakeLightColorScheme.onSurface to KeepsakeLightColorScheme.surface,
            KeepsakeLightColorScheme.onSurfaceVariant to KeepsakeLightColorScheme.background,
            KeepsakeLightSemanticColors.textSecondary to KeepsakeColors.LightBackground,
            KeepsakeLightSemanticColors.accentText to KeepsakeColors.LightBackground,
            KeepsakeLightSemanticColors.onAccent to KeepsakeLightSemanticColors.accent,
        )
    }

    @Test
    fun darkThemeTextPairsMeetAaContrast() {
        assertAaContrast(
            KeepsakeDarkColorScheme.onBackground to KeepsakeDarkColorScheme.background,
            KeepsakeDarkColorScheme.onSurface to KeepsakeDarkColorScheme.surface,
            KeepsakeDarkColorScheme.onSurfaceVariant to KeepsakeDarkColorScheme.background,
            KeepsakeDarkSemanticColors.textSecondary to KeepsakeColors.DarkBackground,
            KeepsakeDarkSemanticColors.accentText to KeepsakeColors.DarkBackground,
            KeepsakeDarkSemanticColors.onAccent to KeepsakeDarkSemanticColors.accent,
        )
    }

    @Test
    fun semanticTonesMeetAaContrastInBothThemes() {
        val light = KeepsakeLightSemanticColors
        val dark = KeepsakeDarkSemanticColors
        assertAaContrast(
            light.success to KeepsakeColors.LightBackground,
            light.warning to KeepsakeColors.LightBackground,
            light.info to KeepsakeColors.LightBackground,
            light.onSuccessContainer to light.successContainer,
            light.onWarningContainer to light.warningContainer,
            light.onInfoContainer to light.infoContainer,
            dark.success to KeepsakeColors.DarkBackground,
            dark.warning to KeepsakeColors.DarkBackground,
            dark.info to KeepsakeColors.DarkBackground,
            dark.onSuccessContainer to dark.successContainer,
            dark.onWarningContainer to dark.warningContainer,
            dark.onInfoContainer to dark.infoContainer,
        )
    }

    @Test
    fun containerTextMeetsAaContrast() {
        assertAaContrast(
            KeepsakeLightColorScheme.onPrimary to KeepsakeLightColorScheme.primary,
            KeepsakeLightColorScheme.onPrimaryContainer to KeepsakeLightColorScheme.primaryContainer,
            KeepsakeLightColorScheme.onError to KeepsakeLightColorScheme.error,
            KeepsakeLightColorScheme.onErrorContainer to KeepsakeLightColorScheme.errorContainer,
            KeepsakeDarkColorScheme.onPrimary to KeepsakeDarkColorScheme.primary,
            KeepsakeDarkColorScheme.onPrimaryContainer to KeepsakeDarkColorScheme.primaryContainer,
            KeepsakeDarkColorScheme.onError to KeepsakeDarkColorScheme.error,
            KeepsakeDarkColorScheme.onErrorContainer to KeepsakeDarkColorScheme.errorContainer,
        )
    }

    @Test
    fun navigationHasFivePrimaryDestinations() {
        assertTrue(
            com.keepsake.core.ui.components.KeepsakeDestinations.primary.map { it.label } ==
                listOf("Home", "Library", "Search", "Timeline", "Assistant"),
        )
    }
}
