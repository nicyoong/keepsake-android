package com.keepsake.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

/**
 * The explicit theme strategy for Keepsake.
 *
 * @param darkTheme true forces dark, false forces light, null follows the
 * Android system setting.
 */
@Composable
fun KeepsakeTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val useDark = darkTheme ?: isSystemInDarkTheme()
    val colorScheme = if (useDark) KeepsakeDarkColorScheme else KeepsakeLightColorScheme
    val semanticColors =
        if (useDark) KeepsakeDarkSemanticColors else KeepsakeLightSemanticColors

    CompositionLocalProvider(LocalKeepsakeColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = KeepsakeTypography,
            shapes = KeepsakeShapes,
            content = content,
        )
    }
}

/** Access to tokens that do not have a direct Material 3 role. */
object KeepsakeTheme {
    val colors: KeepsakeSemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalKeepsakeColors.current
}
