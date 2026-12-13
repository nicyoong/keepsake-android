package com.keepsake.core.ui.showcase

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesignSystemShowcaseTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showcaseRendersEverySection() {
        compose.setContent { DesignSystemShowcase() }
        compose.onNodeWithText("Keepsake design system").assertIsDisplayed()
        compose.onAllNodesWithText("Display").onFirst().assertExists()
        compose.onNodeWithText("Documents").assertExists()
        compose.onNodeWithText("States").assertExists()
    }

    @Test
    fun showcaseCanSwitchToTheDarkTheme() {
        compose.setContent { DesignSystemShowcase() }
        compose.onNodeWithText("Dark").performClick()
        compose.onNodeWithText("Keepsake design system").assertIsDisplayed()
    }
}
