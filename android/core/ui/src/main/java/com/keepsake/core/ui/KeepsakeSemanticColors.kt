package com.keepsake.core.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Semantic tokens that have no Material 3 role or that need a stronger
 * accessible value than the role provides. Read them through
 * [KeepsakeTheme.colors].
 */
@Immutable
data class KeepsakeSemanticColors(
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentText: Color,
    val border: Color,
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val disabled: Color,
    val disabledContainer: Color,
    val selected: Color,
    val onSelected: Color,
    val focus: Color,
)

val KeepsakeLightSemanticColors = KeepsakeSemanticColors(
    textPrimary = KeepsakeColors.LightTextPrimary,
    textSecondary = KeepsakeColors.LightTextSecondary,
    accent = KeepsakeColors.LightAccent,
    onAccent = KeepsakeColors.LightTextPrimary,
    accentText = KeepsakeColors.LightAccentText,
    border = KeepsakeColors.LightBorder,
    success = KeepsakeColors.LightSuccess,
    successContainer = KeepsakeColors.LightSuccessContainer,
    onSuccessContainer = KeepsakeColors.LightOnSuccessContainer,
    warning = KeepsakeColors.LightWarning,
    warningContainer = KeepsakeColors.LightWarningContainer,
    onWarningContainer = KeepsakeColors.LightOnWarningContainer,
    info = KeepsakeColors.LightInfo,
    infoContainer = KeepsakeColors.LightInfoContainer,
    onInfoContainer = KeepsakeColors.LightOnInfoContainer,
    disabled = KeepsakeColors.LightDisabled,
    disabledContainer = KeepsakeColors.LightDisabledContainer,
    selected = KeepsakeColors.LightSelected,
    onSelected = KeepsakeColors.LightOnSelected,
    focus = KeepsakeColors.LightFocus,
)

val KeepsakeDarkSemanticColors = KeepsakeSemanticColors(
    textPrimary = KeepsakeColors.DarkTextPrimary,
    textSecondary = KeepsakeColors.DarkTextSecondary,
    accent = KeepsakeColors.DarkAccent,
    onAccent = KeepsakeColors.DarkBackground,
    accentText = KeepsakeColors.DarkAccentText,
    border = KeepsakeColors.DarkBorder,
    success = KeepsakeColors.DarkSuccess,
    successContainer = KeepsakeColors.DarkSuccessContainer,
    onSuccessContainer = KeepsakeColors.DarkOnSuccessContainer,
    warning = KeepsakeColors.DarkWarning,
    warningContainer = KeepsakeColors.DarkWarningContainer,
    onWarningContainer = KeepsakeColors.DarkOnWarningContainer,
    info = KeepsakeColors.DarkInfo,
    infoContainer = KeepsakeColors.DarkInfoContainer,
    onInfoContainer = KeepsakeColors.DarkOnInfoContainer,
    disabled = KeepsakeColors.DarkDisabled,
    disabledContainer = KeepsakeColors.DarkDisabledContainer,
    selected = KeepsakeColors.DarkSelected,
    onSelected = KeepsakeColors.DarkOnSelected,
    focus = KeepsakeColors.DarkFocus,
)

internal val LocalKeepsakeColors = staticCompositionLocalOf { KeepsakeLightSemanticColors }
