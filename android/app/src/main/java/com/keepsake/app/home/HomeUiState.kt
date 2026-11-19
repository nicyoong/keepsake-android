package com.keepsake.app.home

/** Immutable state for the home screen. No fabricated activity is included. */
data class HomeUiState(
    val greetingName: String? = null,
    val documentsSaved: Int = 0,
    val recentlyProcessed: Int = 0,
    val recentActivity: List<HomeActivity> = emptyList(),
    val upcomingEvents: List<HomeEvent> = emptyList(),
) {
    val greeting: String
        get() = greetingName?.let { "Welcome back, $it" } ?: "Welcome back"

    val hasRecentActivity: Boolean
        get() = recentActivity.isNotEmpty()

    val hasUpcomingEvents: Boolean
        get() = upcomingEvents.isNotEmpty()
}

/** A future recent activity row. Kept empty until document processing exists. */
data class HomeActivity(
    val title: String,
    val timestamp: String,
)

/** A future upcoming event row. Kept empty until events exist. */
data class HomeEvent(
    val title: String,
    val date: String,
)
