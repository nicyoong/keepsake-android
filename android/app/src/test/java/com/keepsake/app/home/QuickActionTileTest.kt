package com.keepsake.app.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeIcons
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class QuickActionTileTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun unavailableTileIsDisabledAndSaysComingSoon() {
        compose.setContent {
            KeepsakeTheme(darkTheme = false) {
                QuickActionTile(
                    icon = KeepsakeIcons.Document,
                    title = "Import",
                    enabled = false,
                    onClick = {},
                )
            }
        }

        compose.onNodeWithText("Import").assertIsNotEnabled()
        compose.onNodeWithText("Coming soon").assertIsDisplayed()
    }
}
