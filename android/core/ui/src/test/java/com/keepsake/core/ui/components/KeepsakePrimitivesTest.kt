package com.keepsake.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakePrimitivesTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tagsRenderEveryTone() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeTag("Neutral")
                KeepsakeTag("Accent", tone = KeepsakeTagTone.Accent)
                KeepsakeTag("Success", tone = KeepsakeTagTone.Success)
                KeepsakeTag("Warning", tone = KeepsakeTagTone.Warning)
                KeepsakeTag("Danger", tone = KeepsakeTagTone.Danger)
            }
        }
        compose.onNodeWithText("Neutral").assertIsDisplayed()
        compose.onNodeWithText("Danger").assertIsDisplayed()
    }

    @Test
    fun statusIndicatorsRenderEveryTone() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeStatusIndicator("Neutral", tone = KeepsakeStatusTone.Neutral)
                KeepsakeStatusIndicator("Accent", tone = KeepsakeStatusTone.Accent)
                KeepsakeStatusIndicator("Success", tone = KeepsakeStatusTone.Success)
                KeepsakeStatusIndicator("Warning", tone = KeepsakeStatusTone.Warning)
                KeepsakeStatusIndicator("Danger", tone = KeepsakeStatusTone.Danger)
                KeepsakeStatusIndicator("Info", tone = KeepsakeStatusTone.Info)
                KeepsakeStatusIndicator("Custom", color = Color.Red)
            }
        }
        compose.onNodeWithText("Success").assertIsDisplayed()
        compose.onNodeWithText("Custom").assertIsDisplayed()
    }

    @Test
    fun dividerAndMetadataRowRender() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDivider()
                KeepsakeMetadataRow(label = "Created", value = "Nov 19, 2026")
            }
        }
        compose.onNodeWithText("Created").assertIsDisplayed()
        compose.onNodeWithText("Nov 19, 2026").assertIsDisplayed()
    }

    @Test
    fun thumbnailsRenderSelectedAndPlain() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeDocumentThumbnail(contentDescription = "Plain")
                KeepsakeDocumentThumbnail(selected = true, contentDescription = "Selected")
            }
        }
        compose.onNodeWithContentDescription("Plain").assertIsDisplayed()
        compose.onNodeWithContentDescription("Selected").assertIsDisplayed()
    }
}
