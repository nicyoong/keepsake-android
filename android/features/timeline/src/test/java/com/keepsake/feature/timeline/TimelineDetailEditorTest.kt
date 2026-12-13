package com.keepsake.feature.timeline

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEvent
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
class TimelineDetailEditorTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Europe/Berlin")
    private val event = TimelineEvent(
        id = "e1",
        title = "Dentist visit",
        description = "Bring the insurance card.",
        category = EventCategory.APPOINTMENT,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 10)),
        confidence = Confidence.HIGH,
        createdAt = 1L,
        updatedAt = 1L,
    )
    private val state = TimelineUiState(
        today = LocalDate.of(2026, 4, 1),
        month = YearMonth.of(2026, 4),
        zone = zone,
        selected = event,
        isLoading = false,
    )

    @Test
    fun `the detail sheet shows the event`() {
        compose.setContent {
            KeepsakeTheme {
                TimelineDetailSheet(state, TimelineActions(), zone)
            }
        }
        compose.onNodeWithText("Dentist visit").assertExists()
        compose.onNodeWithText("Bring the insurance card.").assertExists()
        compose.onNodeWithText("Mark complete").assertExists()
    }

    @Test
    fun `the editor sheet shows a new event form`() {
        val editor = EventEditorState(title = "Dentist visit", date = LocalDate.of(2026, 4, 10))
        compose.setContent {
            KeepsakeTheme {
                TimelineEditorSheet(editor, emptyList(), TimelineActions())
            }
        }
        compose.onNodeWithText("New event").assertExists()
        compose.onNodeWithText("Create").assertExists()
        compose.onNodeWithText("Category").assertExists()
    }
}
