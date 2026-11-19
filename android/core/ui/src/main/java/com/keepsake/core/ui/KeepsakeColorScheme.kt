package com.keepsake.core.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme

val KeepsakeLightColorScheme: ColorScheme = lightColorScheme(
    primary = KeepsakeColors.LightAccent,
    onPrimary = androidx.compose.ui.graphics.Color.White,
    primaryContainer = KeepsakeColors.LightSelected,
    onPrimaryContainer = KeepsakeColors.LightTextPrimary,
    secondary = KeepsakeColors.LightTextSecondary,
    onSecondary = androidx.compose.ui.graphics.Color.White,
    background = KeepsakeColors.LightBackground,
    onBackground = KeepsakeColors.LightTextPrimary,
    surface = KeepsakeColors.LightSurface,
    onSurface = KeepsakeColors.LightTextPrimary,
    onSurfaceVariant = KeepsakeColors.LightTextSecondary,
    outline = KeepsakeColors.LightBorder,
    outlineVariant = KeepsakeColors.LightBorder,
    error = KeepsakeColors.LightError,
    onError = androidx.compose.ui.graphics.Color.White,
)

val KeepsakeDarkColorScheme: ColorScheme = darkColorScheme(
    primary = KeepsakeColors.DarkAccent,
    onPrimary = androidx.compose.ui.graphics.Color.Black,
    primaryContainer = KeepsakeColors.DarkSelected,
    onPrimaryContainer = KeepsakeColors.DarkTextPrimary,
    secondary = KeepsakeColors.DarkTextSecondary,
    onSecondary = androidx.compose.ui.graphics.Color.Black,
    background = KeepsakeColors.DarkBackground,
    onBackground = KeepsakeColors.DarkTextPrimary,
    surface = KeepsakeColors.DarkSurface,
    onSurface = KeepsakeColors.DarkTextPrimary,
    onSurfaceVariant = KeepsakeColors.DarkTextSecondary,
    outline = KeepsakeColors.DarkBorder,
    outlineVariant = KeepsakeColors.DarkBorder,
    error = KeepsakeColors.DarkError,
    onError = androidx.compose.ui.graphics.Color.Black,
)
