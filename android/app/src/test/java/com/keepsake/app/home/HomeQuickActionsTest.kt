package com.keepsake.app.home

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class HomeQuickActionsTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun importAndCaptureAreExplicitlyUnavailable() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) { HomeQuickActions(onSearch = {}) }
        }

        compose.onNodeWithText("Import").assertIsNotEnabled()
        compose.onNodeWithText("Capture").assertIsNotEnabled()
        compose.onAllNodesWithText("Coming soon").assertCountEquals(2)
    }

    @Test
    fun searchOpensSearch() {
        var searched = false
        compose.setContent {
            KeepsakeTheme(darkTheme = true) { HomeQuickActions(onSearch = { searched = true }) }
        }

        compose.onNodeWithText("Search").performClick()

        assertTrue(searched)
    }
}
