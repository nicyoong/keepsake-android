package com.keepsake.core.ui

import androidx.compose.ui.graphics.Color

/**
 * Semantic color tokens for the Keepsake visual identity.
 *
 * These are the raw values; [KeepsakeLightColorScheme] and [KeepsakeDarkColorScheme]
 * map them onto Material 3 roles. Keep this file the single source of truth.
 */
object KeepsakeColors {

    // Light
    val LightBackground = Color(0xFFF7F6F2)
    val LightSurface = Color(0xFFFFFFFF)
    val LightTextPrimary = Color(0xFF242522)
    val LightTextSecondary = Color(0xFF777870)
    val LightAccent = Color(0xFFA88960)
    val LightBorder = Color(0xFFE8E6DF)

    val LightSuccess = Color(0xFF4E7A5A)
    val LightWarning = Color(0xFFB07E3A)
    val LightError = Color(0xFFB14A3A)
    val LightInfo = Color(0xFF4A6B8A)
    val LightDisabled = Color(0xFFBDBDB4)
    val LightSelected = Color(0xFFF0EAD9)
    val LightFocus = Color(0xFF8A6D48)

    // Dark
    val DarkBackground = Color(0xFF171816)
    val DarkSurface = Color(0xFF20211E)
    val DarkTextPrimary = Color(0xFFF1EFE9)
    val DarkTextSecondary = Color(0xFFA6A69D)
    val DarkAccent = Color(0xFFC2A47A)
    val DarkBorder = Color(0xFF33342F)

    val DarkSuccess = Color(0xFF7FB88C)
    val DarkWarning = Color(0xFFD9A85C)
    val DarkError = Color(0xFFE08878)
    val DarkInfo = Color(0xFF8FB2D4)
    val DarkDisabled = Color(0xFF5A5A52)
    val DarkSelected = Color(0xFF2A2C28)
    val DarkFocus = Color(0xFFD9B98C)
}
