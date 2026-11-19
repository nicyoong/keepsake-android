package com.keepsake.core.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Spacing scale on a 4dp grid. Feature code should use these values instead of
 * literal dp values.
 */
object Spacing {
    val Xs = 4.dp
    val Sm = 8.dp
    val Md = 12.dp
    val Lg = 16.dp
    val Xl = 20.dp
    val Xxl = 24.dp
    val Xxxl = 32.dp
    val Huge = 40.dp
    val Giant = 48.dp
}

/** Corner radii. Pill is intentionally much larger than the scale. */
object KeepsakeRadii {
    val Xs = 4.dp
    val Sm = 6.dp
    val Md = 8.dp
    val Lg = 12.dp
    val Xl = 16.dp
    val Pill = 50.dp
}

/** One restrained shape family for every component. */
val KeepsakeShapes = Shapes(
    extraSmall = RoundedCornerShape(KeepsakeRadii.Xs),
    small = RoundedCornerShape(KeepsakeRadii.Sm),
    medium = RoundedCornerShape(KeepsakeRadii.Md),
    large = RoundedCornerShape(KeepsakeRadii.Lg),
    extraLarge = RoundedCornerShape(KeepsakeRadii.Xl),
)

/** Dimension tokens for layout, icons, borders, and elevation. */
object Dimens {
    val SpacingXs = Spacing.Xs
    val SpacingSm = Spacing.Sm
    val SpacingMd = Spacing.Md
    val SpacingLg = Spacing.Lg
    val SpacingXl = Spacing.Xl
    val SpacingXxl = Spacing.Xxl
    val SpacingXxxl = Spacing.Xxxl

    val ScreenPadding = Spacing.Lg
    val ScreenPaddingHorizontal = Spacing.Lg
    val ScreenPaddingVertical = Spacing.Lg
    val SectionGap = Spacing.Xxl
    val ComponentGap = Spacing.Sm
    val ListGap = Spacing.Md
    val ContentMaxWidth = 720.dp

    val TouchTargetMin = Spacing.Giant
    val ThumbnailSize = Spacing.Huge
    val StatusDot = Spacing.Sm
    val IconXs = 12.dp
    val IconSm = 16.dp
    val IconMd = 20.dp
    val IconLg = 24.dp
    val IconXl = Spacing.Xxxl

    val BorderWidth = 1.dp
    val BorderWidthStrong = 2.dp

    val ElevationNone = 0.dp
    val ElevationLow = 1.dp
    val ElevationMedium = 2.dp
    val ElevationHigh = 3.dp
}
