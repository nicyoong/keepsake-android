package com.keepsake.core.ui.components

import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeDarkSemanticColors
import com.keepsake.core.ui.KeepsakeLightSemanticColors
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeThemeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun themeSwitchesSemanticColorsExplicitly() {
        val dark = mutableStateOf(false)
        var seen = KeepsakeLightSemanticColors
        compose.setContent {
            KeepsakeTheme(darkTheme = dark.value) {
                val colors = KeepsakeTheme.colors
                SideEffect { seen = colors }
            }
        }

        compose.waitForIdle()
        assertEquals(KeepsakeLightSemanticColors, seen)

        compose.runOnIdle { dark.value = true }
        compose.waitForIdle()
        assertEquals(KeepsakeDarkSemanticColors, seen)
    }
}
