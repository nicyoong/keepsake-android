package com.keepsake.core.ui.components

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeTextFieldTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun textFieldShowsErrorText() {
        compose.setContent {
            KeepsakeTheme {
                KeepsakeTextField(
                    value = "",
                    onValueChange = {},
                    label = "Name",
                    error = "This field is required.",
                )
            }
        }

        compose.onNodeWithText("This field is required.").assertIsDisplayed()
    }
}
