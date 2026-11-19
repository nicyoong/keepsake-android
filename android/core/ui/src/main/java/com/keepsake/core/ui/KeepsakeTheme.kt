package com.keepsake.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * The explicit theme strategy for Keepsake.
 *
 * @param darkTheme true forces dark, false forces light, null follows system.
 */
@Composable
fun KeepsakeTheme(
    darkTheme: Boolean? = null,
    content: @Composable () -> Unit,
) {
    val useDark = darkTheme ?: isSystemInDarkTheme()
    val colorScheme = if (useDark) KeepsakeDarkColorScheme else KeepsakeLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KeepsakeTypography,
        shapes = KeepsakeShapes,
        content = content,
    )
}


