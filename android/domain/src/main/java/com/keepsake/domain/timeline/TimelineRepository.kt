package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.ReviewStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow

/** A timeline read request. Filters run in SQL; empty sets leave a dimension open. */
data class TimelineQuery(
    val window: TimelineWindow = TimelineWindow.UPCOMING,
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val categories: Set<EventCategory> = emptySet(),
    val verification: Set<ReviewStatus> = emptySet(),
    val documentId: String? = null,
    val includeCompleted: Boolean = false,
    val includeDismissed: Boolean = false,
    val limit: Int = DEFAULT_LIMIT,
) {
    init {
        require(limit in 1..MAX_LIMIT) { "limit must be between 1 and $MAX_LIMIT" }
    }

    companion object {
        const val DEFAULT_LIMIT = 300
        const val MAX_LIMIT = 500
    }
}

/** Events of one calendar day, already ordered by time. */
data class TimelineSection(val date: LocalDate, val events: List<TimelineEvent>) {
    val hasDeadline: Boolean get() = events.any { it.isOpenDeadline }
}

/** One database read, aggregated and grouped for display. */
data class TimelineSnapshot(
    val window: DateWindow,
    val events: List<TimelineEvent>,
    val sections: List<TimelineSection>,
    val hasMore: Boolean,
)

/** Counts for the timeline header. */
data class TimelineOverview(
    val today: Int = 0,
    val overdue: Int = 0,
    val upcoming: Int = 0,
    val total: Int = 0,
    val next: TimelineEvent? = null,
)

/** A document an event can be linked to. */
data class TimelineDocument(val id: String, val title: String, val type: String)

object TimelineGrouping {
    /** Groups by the viewer local day, newest first or oldest first as [ascending] says. */
    fun group(
        events: List<TimelineEvent>,
        zone: ZoneId,
        ascending: Boolean = true,
    ): List<TimelineSection> = events
        .groupBy { it.timing.dateIn(zone) ?: LocalDate.MAX }
        .toSortedMap(if (ascending) compareBy { it } else compareByDescending { it })
        .map { (date, rows) ->
            TimelineSection(
                date = date,
                events = rows.sortedWith(compareBy({ it.startInstant(zone) }, { it.title })),
            )
        }
}

interface TimelineRepository {
    fun observe(query: TimelineQuery): Flow<TimelineSnapshot>

    fun observeOverview(soonDays: Int = DeadlineEvaluator.DEFAULT_SOON_DAYS): Flow<TimelineOverview>

    fun observeDensity(month: YearMonth): Flow<Map<LocalDate, Int>>

    fun observeEvent(id: String): Flow<TimelineEvent?>

    suspend fun event(id: String): TimelineEvent?

    suspend fun documents(): List<TimelineDocument>
}

/** A user supplied event body. Null leads keep the category default. */
data class EventDraft(
    val title: String,
    val description: String? = null,
    val category: EventCategory = EventCategory.CUSTOM,
    val timing: EventTiming,
    val documentIds: List<String> = emptyList(),
    val reminderLeadDays: Set<Int>? = null,
) {
    init {
        require(title.isNotBlank()) { "title must not be blank" }
    }
}

interface TimelineEventEditor {
    suspend fun create(draft: EventDraft, at: Long): String?

    suspend fun update(id: String, draft: EventDraft, at: Long): Boolean

    suspend fun complete(id: String, at: Long): Boolean

    suspend fun reopen(id: String, at: Long): Boolean

    suspend fun dismiss(id: String, at: Long): Boolean

    suspend fun confirm(id: String, at: Long): Boolean

    suspend fun reject(id: String, at: Long): Boolean
}
