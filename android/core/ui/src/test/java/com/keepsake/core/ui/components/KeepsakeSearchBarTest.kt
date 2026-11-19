package com.keepsake.core.ui.components

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.keepsake.core.ui.KeepsakeTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class KeepsakeSearchBarTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun searchBarEmitsTypedQuery() {
        lateinit var query: MutableState<String>
        compose.setContent {
            KeepsakeTheme {
                val state = remember { mutableStateOf("") }
                query = state
                KeepsakeSearchBar(query = state.value, onQueryChange = { state.value = it })
            }
        }

        compose.onNode(hasSetTextAction()).performTextInput("budget")
        assertEquals("budget", query.value)
    }
}
