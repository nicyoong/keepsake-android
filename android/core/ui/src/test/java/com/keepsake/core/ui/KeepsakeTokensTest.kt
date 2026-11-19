package com.keepsake.core.ui

import androidx.compose.ui.graphics.Color
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class KeepsakeTokensTest {

    @Test
    fun lightAndDarkBackgroundsDiffer() {
        assertNotEquals(
            KeepsakeLightColorScheme.background,
            KeepsakeDarkColorScheme.background,
        )
    }

    @Test
    fun lightAccentMatchesBronze() {
        assertEquals(Color(0xFFA88960).value, KeepsakeColors.LightAccent.value)
    }

    @Test
    fun darkAccentMatchesBronze() {
        assertEquals(Color(0xFFC2A47A).value, KeepsakeColors.DarkAccent.value)
    }

    @Test
    fun touchTargetIsFortyEightDp() {
        assertEquals(48, Dimens.TouchTargetMin.value.toInt())
    }
}
