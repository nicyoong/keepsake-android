package com.keepsake.feature.timeline

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.keepsake.core.ui.KeepsakeTheme
import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.TimelineEvent
import com.keepsake.domain.timeline.TimelineGrouping
import com.keepsake.domain.timeline.TimelineOverview
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TimelineScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 4, 1)

    private val event = TimelineEvent(
        id = "e1",
        title = "Insurance renewal",
        description = null,
        category = EventCategory.POLICY_RENEWAL,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 4, 10)),
        sources = listOf(
            com.keepsake.domain.timeline.EventSource("d1", documentTitle = "Policy.pdf"),
        ),
        confidence = Confidence.HIGH,
        createdAt = 1L,
        updatedAt = 1L,
    )

    private fun state(
        events: List<TimelineEvent> = listOf(event),
        total: Int = 1,
        categories: Set<EventCategory> = emptySet(),
    ) = TimelineUiState(
        today = today,
        month = YearMonth.of(2026, 4),
        zone = zone,
        categories = categories,
        sections = TimelineGrouping.group(events, zone),
        overview = TimelineOverview(today = 0, overdue = 0, upcoming = 1, total = total),
        density = events.associate { (it.dateIn(zone) ?: today) to 1 },
        isLoading = false,
    )

    private fun timeline(state: TimelineUiState, actions: TimelineActions = TimelineActions()) {
        compose.setContent { KeepsakeTheme { TimelineScreen(state, actions) } }
    }

    private fun scrollTo(text: String) {
        compose.onNodeWithTag(TIMELINE_LIST).performScrollToNode(hasText(text))
    }

    @Test
    fun `events render with their date header, source and category`() {
        timeline(state())

        compose.onNodeWithText("Timeline").assertIsDisplayed()
        scrollTo("Insurance renewal")
        compose.onNodeWithText("Insurance renewal").assertIsDisplayed()
        compose.onNodeWithText("Policy renewal").assertIsDisplayed()
        compose.onNodeWithText("Policy.pdf").assertIsDisplayed()
    }

    @Test
    fun `the month label and calendar are shown`() {
        timeline(state())

        compose.onNodeWithText("April 2026").assertIsDisplayed()
        compose.onNodeWithTag(TIMELINE_LIST)
            .performScrollToNode(hasContentDescription("10 april, 1 events"))
        compose.onNodeWithContentDescription("10 april, 1 events").assertIsDisplayed()
    }

    @Test
    fun `an empty timeline offers to create an event`() {
        var created = 0
        timeline(state(emptyList(), total = 0), TimelineActions(create = { created++ }))

        scrollTo("No events yet")
        compose.onNodeWithText("No events yet").assertIsDisplayed()
        compose.onNodeWithText("Create an event").performClick()
        assertEquals(1, created)
    }

    @Test
    fun `a filtered empty state offers to clear filters`() {
        var cleared = 0
        timeline(
            state(emptyList(), categories = setOf(EventCategory.PAYMENT_DUE)),
            TimelineActions(clearFilters = { cleared++ }),
        )

        scrollTo("No events match")
        compose.onNodeWithText("No events match").assertIsDisplayed()
        compose.onNodeWithText("Clear filters").performClick()
        assertEquals(1, cleared)
    }

    @Test
    fun `tapping a calendar day selects it`() {
        var selected: LocalDate? = null
        timeline(state(), TimelineActions(selectDate = { selected = it }))

        compose.onNodeWithTag(TIMELINE_LIST).performScrollToNode(hasContentDescription("2 april"))
        compose.onNodeWithContentDescription("2 april").performClick()

        assertEquals(LocalDate.of(2026, 4, 2), selected)
    }

    @Test
    fun `tapping an event opens its detail`() {
        var opened: TimelineEvent? = null
        timeline(state(), TimelineActions(selectEvent = { opened = it }))

        scrollTo("Insurance renewal")
        compose.onNodeWithText("Insurance renewal").performClick()

        assertEquals("e1", opened?.id)
    }
}
