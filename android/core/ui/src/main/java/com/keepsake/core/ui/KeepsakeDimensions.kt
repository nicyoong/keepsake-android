package com.keepsake.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Consistent corner radii. Keepsake prefers a single restrained radius.
 */
val KeepsakeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

/**
 * Dimension tokens on a 4dp grid.
 */
object Dimens {
    val ScreenPadding = 16.dp
    val SectionGap = 20.dp
    val ComponentGap = 8.dp
    val ListGap = 12.dp
    val ContentMaxWidth = 720.dp

    val TouchTargetMin = 48.dp
    val IconXs = 12.dp
    val IconSm = 16.dp
    val IconMd = 20.dp
    val IconLg = 24.dp
    val IconXl = 32.dp

    val BorderWidth = 1.dp

    val ElevationLow = 1.dp
    val ElevationHigh = 3.dp
}
