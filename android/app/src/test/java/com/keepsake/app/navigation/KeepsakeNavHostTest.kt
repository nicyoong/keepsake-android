package com.keepsake.app.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class KeepsakeNavHostTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun LibrarySlot(onOpenDocument: (String) -> Unit = {}) {
        TextButton(onClick = { onOpenDocument("doc-1") }) { Text("Saved knowledge lives here.") }
    }

    @Test
    fun switchesBetweenPrimaryDestinations() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                KeepsakeNavHost(
                    startDestination = LibraryRoute(),
                    library = { _, open -> LibrarySlot(open) },
                    search = { Text("Search placeholder") },
                    timeline = { _, _ -> Text("Timeline placeholder") },
                    assistant = { Text("Assistant slot") },
                )
            }
        }
        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
        compose.onNodeWithText("Search").performClick()
        compose.onNodeWithText("Search placeholder").assertIsDisplayed()
        compose.onNodeWithText("Search").assertIsSelected()
        compose.onNodeWithText("Timeline").performClick()
        compose.onNodeWithText("Timeline placeholder").assertIsDisplayed()
        compose.onNodeWithText("Assistant").performClick()
        compose.onNodeWithText("Assistant slot").assertIsDisplayed()
    }

    @Test
    fun opensADocumentAndReturnsToTheLibrary() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                KeepsakeNavHost(
                    startDestination = LibraryRoute(),
                    library = { _, open -> LibrarySlot(open) },
                    documentDetail = { back, _ ->
                        TextButton(onClick = back) { Text("Back to library") }
                    },
                )
            }
        }

        compose.onNodeWithText("Saved knowledge lives here.").performClick()
        compose.onNodeWithText("Back to library").assertIsDisplayed()
        compose.onNodeWithText("Back to library").performClick()
        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
    }

    @Test
    fun opensTheRelationshipExplorerForADocument() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                KeepsakeNavHost(
                    startDestination = GraphRoute(documentId = "d1"),
                    graph = { documentId, _, _, _ ->
                        Text("Relationships for $documentId")
                    },
                )
            }
        }

        compose.onNodeWithText("Relationships for d1").assertIsDisplayed()
    }

    @Test
    fun opensTheAssistantDestination() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                KeepsakeNavHost(
                    startDestination = AssistantRoute,
                    assistant = { open -> TextButton(onClick = { open("doc-1", 2, null, "Renewal") }) { Text("Assistant slot") } },
                    documentDetail = { _, _ -> Text("Document detail") },
                )
            }
        }
        compose.onNodeWithText("Assistant slot").assertIsDisplayed().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Document detail").assertIsDisplayed()
    }

    @Test
    fun backReturnsToThePreviousDestination() {
        compose.setContent {
            KeepsakeTheme(darkTheme = true) {
                KeepsakeNavHost(
                    startDestination = LibraryRoute(),
                    library = { _, open -> LibrarySlot(open) },
                    search = { Text("Search placeholder") },
                    timeline = { _, _ -> Text("Timeline placeholder") },
                )
            }
        }
        compose.onNodeWithText("Search").performClick()
        compose.waitForIdle()

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()

        compose.onNodeWithText("Saved knowledge lives here.").assertIsDisplayed()
    }
}
