package com.keepsake.feature.timeline

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.timeline.TimelineDocument
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TimelineFilterSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    private val state = TimelineUiState(
        today = LocalDate.of(2026, 4, 1),
        month = YearMonth.of(2026, 4),
        zone = ZoneId.of("Europe/Berlin"),
        documents = listOf(TimelineDocument("d1", "Policy.pdf", "PDF")),
        isLoading = false,
    )

    @Test
    fun `the filter sheet shows its sections`() {
        compose.setContent {
            KeepsakeTheme {
                TimelineFilterSheet(state, TimelineActions(), onDismiss = {})
            }
        }
        compose.onNodeWithText("Filter the timeline").assertExists()
        compose.onNodeWithText("Show completed events").assertExists()
        compose.onNodeWithText("Payment due").assertExists()
        compose.onNodeWithText("Done").assertExists()
    }

    @Test
    fun `the settings sheet shows reminder controls`() {
        compose.setContent {
            KeepsakeTheme {
                TimelineSettingsSheet(state, TimelineActions(), onDismiss = {})
            }
        }
        compose.onNodeWithText("Reminders").assertExists()
        compose.onNodeWithText("Show event details in notifications").assertExists()
        compose.onNodeWithText("Lead days by category").assertExists()
    }
}
