package com.keepsake.app.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {

    @Test
    fun defaultStateIsHonestAndEmpty() {
        val state = HomeUiState()

        assertEquals("Welcome back", state.greeting)
        assertEquals(0, state.documentsSaved)
        assertEquals(0, state.recentlyProcessed)
        assertTrue(state.recentActivity.isEmpty())
        assertTrue(state.upcomingEvents.isEmpty())
        assertFalse(state.hasRecentActivity)
        assertFalse(state.hasUpcomingEvents)
    }

    @Test
    fun greetingUsesNameWhenPresent() {
        assertEquals("Welcome back, Ada", HomeUiState(greetingName = "Ada").greeting)
    }

    @Test
    fun activityAndEventFlagsFollowTheirLists() {
        val state = HomeUiState(
            recentActivity = listOf(HomeActivity("Report", "Today")),
            upcomingEvents = listOf(HomeEvent("Renewal", "Dec 1")),
        )

        assertTrue(state.hasRecentActivity)
        assertTrue(state.hasUpcomingEvents)
    }
}
