package com.keepsake.core.ui.components

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeChromeTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun scaffoldRendersItsContent() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeScaffold(topBar = { Text("Top") }) { Text("Body") }
            }
        }
        compose.onNodeWithText("Top").assertIsDisplayed()
        compose.onNodeWithText("Body").assertIsDisplayed()
    }

    @Test
    fun topBarShowsTitleSubtitleAndActions() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeTopBar(
                    title = "Library",
                    subtitle = "12 documents",
                    navigationIcon = { Text("Back") },
                    actions = { Text("Search") },
                )
            }
        }
        compose.onNodeWithText("Library").assertIsDisplayed()
        compose.onNodeWithText("12 documents").assertIsDisplayed()
        compose.onNodeWithText("Back").assertIsDisplayed()
        compose.onNodeWithText("Search").assertIsDisplayed()
    }

    @Test
    fun sectionHeaderShowsTrailingText() {
        compose.setContent {
            KeepsakeTheme { KeepsakeSectionHeader(title = "Documents", trailing = "3 items") }
        }
        compose.onNodeWithText("Documents").assertIsDisplayed()
        compose.onNodeWithText("3 items").assertIsDisplayed()
    }

    @Test
    fun sectionHeaderRunsItsAction() {
        var clicked = false
        compose.setContent {
            KeepsakeTheme {
                KeepsakeSectionHeader(
                    title = "Documents",
                    trailing = "See all",
                    onTrailingClick = { clicked = true },
                )
            }
        }
        compose.onNodeWithText("See all").performClick()
        assertTrue(clicked)
    }
}
