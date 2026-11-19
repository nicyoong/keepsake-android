package com.keepsake.core.ui

import androidx.compose.ui.graphics.Color

/**
 * Raw color values for the Keepsake visual identity.
 *
 * Components must use semantic tokens from [KeepsakeTheme.colors] instead of
 * these values. This object exists so light and dark palettes stay paired and
 * so contrast can be tested in one place.
 */
object KeepsakeColors {

    // Light
    val LightBackground = Color(0xFFF7F6F2)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFEFEDE6)
    val LightTextPrimary = Color(0xFF242522)
    val LightTextSecondary = Color(0xFF676860)
    val LightAccent = Color(0xFFA88960)
    val LightAccentText = Color(0xFF7A5F3C)
    val LightBorder = Color(0xFFE8E6DF)
    val LightOutline = Color(0xFFC9C6BC)

    val LightSuccess = Color(0xFF35603F)
    val LightSuccessContainer = Color(0xFFE3EEE3)
    val LightOnSuccessContainer = Color(0xFF17301C)
    val LightWarning = Color(0xFF7A511C)
    val LightWarningContainer = Color(0xFFF4E6CC)
    val LightOnWarningContainer = Color(0xFF3D2807)
    val LightError = Color(0xFFB14A3A)
    val LightErrorContainer = Color(0xFFF7DDD7)
    val LightOnErrorContainer = Color(0xFF5A1A12)
    val LightInfo = Color(0xFF3D5C78)
    val LightInfoContainer = Color(0xFFDDE8F1)
    val LightOnInfoContainer = Color(0xFF162A3A)
    val LightDisabled = Color(0xFF8A8B83)
    val LightDisabledContainer = Color(0xFFE7E5DE)
    val LightSelected = Color(0xFFF0EAD9)
    val LightOnSelected = Color(0xFF3D2F1C)
    val LightFocus = Color(0xFF7A5F3C)

    // Dark
    val DarkBackground = Color(0xFF171816)
    val DarkSurface = Color(0xFF20211E)
    val DarkSurfaceVariant = Color(0xFF2A2B27)
    val DarkTextPrimary = Color(0xFFF1EFE9)
    val DarkTextSecondary = Color(0xFFA6A69D)
    val DarkAccent = Color(0xFFC2A47A)
    val DarkAccentText = Color(0xFFD9B98C)
    val DarkBorder = Color(0xFF33342F)
    val DarkOutline = Color(0xFF4A4B44)

    val DarkSuccess = Color(0xFF8FBF9B)
    val DarkSuccessContainer = Color(0xFF25382A)
    val DarkOnSuccessContainer = Color(0xFFC7E5CD)
    val DarkWarning = Color(0xFFE0B26B)
    val DarkWarningContainer = Color(0xFF3D2F18)
    val DarkOnWarningContainer = Color(0xFFF3D7A9)
    val DarkError = Color(0xFFE08878)
    val DarkErrorContainer = Color(0xFF4D231C)
    val DarkOnErrorContainer = Color(0xFFF3C9C0)
    val DarkInfo = Color(0xFF9BBBDA)
    val DarkInfoContainer = Color(0xFF223344)
    val DarkOnInfoContainer = Color(0xFFCFE1F1)
    val DarkDisabled = Color(0xFF6F7068)
    val DarkDisabledContainer = Color(0xFF292A26)
    val DarkSelected = Color(0xFF2A2C28)
    val DarkOnSelected = Color(0xFFF1EFE9)
    val DarkFocus = Color(0xFFD9B98C)
}
