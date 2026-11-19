package com.keepsake.core.ui

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** The single typeface family used by Keepsake. */
val KeepsakeFontFamily: FontFamily = FontFamily.SansSerif

private fun keepsakeStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight,
    letterSpacing: Double,
) = TextStyle(
    fontFamily = KeepsakeFontFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
    letterSpacing = letterSpacing.sp,
)

/**
 * A tight editorial scale. Sizes stay close together so screens feel dense
 * without feeling cramped. All values are in sp and follow system font scaling.
 */
val KeepsakeTypography = Typography(
    displayLarge = keepsakeStyle(34, 40, FontWeight.Medium, -0.6),
    displayMedium = keepsakeStyle(32, 38, FontWeight.Medium, -0.6),
    displaySmall = keepsakeStyle(28, 34, FontWeight.Medium, -0.5),
    headlineLarge = keepsakeStyle(26, 32, FontWeight.SemiBold, -0.4),
    headlineMedium = keepsakeStyle(24, 30, FontWeight.SemiBold, -0.3),
    headlineSmall = keepsakeStyle(22, 28, FontWeight.SemiBold, -0.2),
    titleLarge = keepsakeStyle(18, 24, FontWeight.SemiBold, 0.0),
    titleMedium = keepsakeStyle(16, 22, FontWeight.SemiBold, 0.1),
    titleSmall = keepsakeStyle(14, 20, FontWeight.Medium, 0.1),
    bodyLarge = keepsakeStyle(16, 24, FontWeight.Normal, 0.1),
    bodyMedium = keepsakeStyle(14, 20, FontWeight.Normal, 0.2),
    bodySmall = keepsakeStyle(12, 16, FontWeight.Normal, 0.3),
    labelLarge = keepsakeStyle(14, 20, FontWeight.Medium, 0.3),
    labelMedium = keepsakeStyle(12, 16, FontWeight.Medium, 0.5),
    labelSmall = keepsakeStyle(11, 16, FontWeight.Medium, 0.6),
)

/**
 * Semantic names for the six levels used in product designs. They map onto the
 * Material roles above so there is one source of truth.
 */
object KeepsakeTextStyles {
    val Display = KeepsakeTypography.displaySmall
    val Headline = KeepsakeTypography.headlineSmall
    val Title = KeepsakeTypography.titleLarge
    val Body = KeepsakeTypography.bodyMedium
    val Label = KeepsakeTypography.labelMedium
    val Caption = KeepsakeTypography.bodySmall
}
