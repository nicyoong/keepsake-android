package com.keepsake.core.ui

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertTrue
import kotlin.math.pow

/** Asserts WCAG AA contrast (4.5:1) for each foreground and background pair. */
internal fun assertAaContrast(vararg pairs: Pair<Color, Color>) {
    pairs.forEach { (foreground, background) ->
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            ratio >= 4.5,
            "Expected AA contrast for $foreground on $background but was $ratio",
        )
    }
}

private fun contrastRatio(first: Color, second: Color): Double {
    val light = maxOf(luminance(first), luminance(second))
    val dark = minOf(luminance(first), luminance(second))
    return (light + 0.05) / (dark + 0.05)
}

private fun luminance(color: Color): Double {
    val red = linearChannel(color.red)
    val green = linearChannel(color.green)
    val blue = linearChannel(color.blue)
    return 0.2126 * red + 0.7152 * green + 0.0722 * blue
}

private fun linearChannel(value: Float): Double {
    val channel = value.toDouble()
    return if (channel <= 0.03928) {
        channel / 12.92
    } else {
        ((channel + 0.055) / 1.055).pow(2.4)
    }
}
