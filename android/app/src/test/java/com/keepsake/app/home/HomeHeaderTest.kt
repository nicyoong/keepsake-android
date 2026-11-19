package com.keepsake.app.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HomeHeaderTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsGreetingAndExplainsUnavailableSettings() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) { HomeHeader(greeting = "Welcome back") }
        }

        compose.onNodeWithText("Welcome back").assertIsDisplayed()
        compose.onNodeWithContentDescription("Settings, coming soon").assertIsDisplayed()
    }

}
