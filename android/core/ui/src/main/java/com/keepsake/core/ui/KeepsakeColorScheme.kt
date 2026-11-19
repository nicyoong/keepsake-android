package com.keepsake.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/**
 * Material 3 roles mapped from the Keepsake palette.
 *
 * The muted bronze is exposed as [KeepsakeSemanticColors.accent] for
 * decorative fills. Interactive primary uses the darker bronze so labels and
 * icons meet AA contrast on the page background.
 */
val KeepsakeLightColorScheme: ColorScheme = lightColorScheme(
    primary = KeepsakeColors.LightAccentText,
    onPrimary = KeepsakeColors.LightSurface,
    primaryContainer = KeepsakeColors.LightSelected,
    onPrimaryContainer = KeepsakeColors.LightOnSelected,
    inversePrimary = KeepsakeColors.DarkAccent,
    secondary = KeepsakeColors.LightAccentText,
    onSecondary = KeepsakeColors.LightSurface,
    secondaryContainer = KeepsakeColors.LightSurfaceVariant,
    onSecondaryContainer = KeepsakeColors.LightTextPrimary,
    tertiary = KeepsakeColors.LightInfo,
    onTertiary = KeepsakeColors.LightSurface,
    tertiaryContainer = KeepsakeColors.LightInfoContainer,
    onTertiaryContainer = KeepsakeColors.LightOnInfoContainer,
    background = KeepsakeColors.LightBackground,
    onBackground = KeepsakeColors.LightTextPrimary,
    surface = KeepsakeColors.LightSurface,
    onSurface = KeepsakeColors.LightTextPrimary,
    surfaceVariant = KeepsakeColors.LightSurfaceVariant,
    onSurfaceVariant = KeepsakeColors.LightTextSecondary,
    surfaceTint = KeepsakeColors.LightAccent,
    inverseSurface = KeepsakeColors.LightTextPrimary,
    inverseOnSurface = KeepsakeColors.LightBackground,
    error = KeepsakeColors.LightError,
    onError = KeepsakeColors.LightSurface,
    errorContainer = KeepsakeColors.LightErrorContainer,
    onErrorContainer = KeepsakeColors.LightOnErrorContainer,
    outline = KeepsakeColors.LightOutline,
    outlineVariant = KeepsakeColors.LightBorder,
    scrim = KeepsakeColors.LightTextPrimary,
    surfaceBright = KeepsakeColors.LightSurface,
    surfaceDim = KeepsakeColors.LightSurfaceVariant,
    surfaceContainerLowest = KeepsakeColors.LightSurface,
    surfaceContainerLow = KeepsakeColors.LightBackground,
    surfaceContainer = KeepsakeColors.LightSurfaceVariant,
    surfaceContainerHigh = KeepsakeColors.LightBorder,
    surfaceContainerHighest = KeepsakeColors.LightOutline,
)

val KeepsakeDarkColorScheme: ColorScheme = darkColorScheme(
    primary = KeepsakeColors.DarkAccent,
    onPrimary = KeepsakeColors.DarkBackground,
    primaryContainer = KeepsakeColors.DarkSelected,
    onPrimaryContainer = KeepsakeColors.DarkOnSelected,
    inversePrimary = KeepsakeColors.LightAccentText,
    secondary = KeepsakeColors.DarkAccentText,
    onSecondary = KeepsakeColors.DarkBackground,
    secondaryContainer = KeepsakeColors.DarkSurfaceVariant,
    onSecondaryContainer = KeepsakeColors.DarkTextPrimary,
    tertiary = KeepsakeColors.DarkInfo,
    onTertiary = KeepsakeColors.DarkBackground,
    tertiaryContainer = KeepsakeColors.DarkInfoContainer,
    onTertiaryContainer = KeepsakeColors.DarkOnInfoContainer,
    background = KeepsakeColors.DarkBackground,
    onBackground = KeepsakeColors.DarkTextPrimary,
    surface = KeepsakeColors.DarkSurface,
    onSurface = KeepsakeColors.DarkTextPrimary,
    surfaceVariant = KeepsakeColors.DarkSurfaceVariant,
    onSurfaceVariant = KeepsakeColors.DarkTextSecondary,
    surfaceTint = KeepsakeColors.DarkAccent,
    inverseSurface = KeepsakeColors.DarkTextPrimary,
    inverseOnSurface = KeepsakeColors.DarkBackground,
    error = KeepsakeColors.DarkError,
    onError = KeepsakeColors.DarkBackground,
    errorContainer = KeepsakeColors.DarkErrorContainer,
    onErrorContainer = KeepsakeColors.DarkOnErrorContainer,
    outline = KeepsakeColors.DarkOutline,
    outlineVariant = KeepsakeColors.DarkBorder,
    scrim = KeepsakeColors.DarkBackground,
    surfaceBright = KeepsakeColors.DarkSurfaceVariant,
    surfaceDim = KeepsakeColors.DarkBackground,
    surfaceContainerLowest = KeepsakeColors.DarkBackground,
    surfaceContainerLow = KeepsakeColors.DarkSurface,
    surfaceContainer = KeepsakeColors.DarkSurfaceVariant,
    surfaceContainerHigh = KeepsakeColors.DarkBorder,
    surfaceContainerHighest = KeepsakeColors.DarkOutline,
)
