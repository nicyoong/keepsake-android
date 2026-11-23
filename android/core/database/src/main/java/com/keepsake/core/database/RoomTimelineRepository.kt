package com.keepsake.core.database

import com.keepsake.domain.timeline.DateWindow
import com.keepsake.domain.timeline.DeadlineEvaluator
import com.keepsake.domain.timeline.EventAggregator
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.TimelineClock
import com.keepsake.domain.timeline.TimelineDocument
import com.keepsake.domain.timeline.TimelineGrouping
import com.keepsake.domain.timeline.TimelineOverview
import com.keepsake.domain.timeline.TimelineQuery
import com.keepsake.domain.timeline.TimelineRepository
import com.keepsake.domain.timeline.TimelineSnapshot
import com.keepsake.domain.timeline.TimelineToday
import com.keepsake.domain.timeline.TimelineWindow
import com.keepsake.domain.timeline.TimelineWindows
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Reads a timeline page with SQL filtering and ordering, then aggregates rows that share
 * one event and attaches their source links. Only one bounded page is read, so the whole
 * event table is never loaded into memory.
 */
@Singleton
class RoomTimelineRepository @Inject constructor(
    private val events: TimelineEventDao,
    private val clock: TimelineClock,
) : TimelineRepository {

    override fun observe(query: TimelineQuery): Flow<TimelineSnapshot> = flow {
        val zone = clock.zone()
        val offset = offsetMillis(zone)
        val window = TimelineWindows.resolve(
            query.window,
            TimelineToday.resolve(clock),
            query.from,
            query.to,
        )
        emitAll(
            events.observeWindow(
                offsetMillis = offset,
                includeDismissed = query.includeDismissed.asInt(),
                includeCompleted = query.includeCompleted.asInt(),
                from = window.from,
                to = window.toInclusive,
                categories = query.categories.map { it.name },
                categoryCount = query.categories.size,
                verification = query.verification.map { it.name },
                verificationCount = query.verification.size,
                documentId = query.documentId,
                limit = query.limit,
            ).map { rows -> snapshot(rows, query, window, zone) },
        )
    }

    override fun observeOverview(soonDays: Int): Flow<TimelineOverview> = flow {
        val today = TimelineToday.resolve(clock)
        val offset = offsetMillis(clock.zone())
        val deadlines = EventCategory.entries.filter { it.deadline }.map { it.name }
        val next = flow {
            emit(
                events.nextDeadline(today, offset, 0, 0, deadlines)
                    ?.let { row -> row.event.toTimeline() },
            )
        }
        emitAll(
            combine(
                events.observeCountOn(today, offset, 0, 1),
                events.observeOverdue(today, offset, 0, 0, deadlines),
                events.observeDeadlineCount(today, today.plusDays(soonDays.toLong()), offset, 0, 0, deadlines),
                events.observeTotal(0, 0),
                next,
            ) { todayCount, overdue, upcoming, total, nextEvent ->
                TimelineOverview(todayCount, overdue, upcoming, total, nextEvent)
            },
        )
    }

    override fun observeDensity(month: YearMonth): Flow<Map<LocalDate, Int>> = flow {
        val offset = offsetMillis(clock.zone())
        emitAll(
            events.observeDensity(offset, 0, 0, month.atDay(1), month.atEndOfMonth())
                .map { counts -> counts.associate { LocalDate.parse(it.day) to it.total } },
        )
    }

    override fun observeEvent(id: String): Flow<com.keepsake.domain.timeline.TimelineEvent?> =
        events.observeById(id).map { entity ->
            entity?.let { row -> row.toTimeline(events.linksFor(listOf(id)).map { it.toSource() }) }
        }

    override suspend fun event(id: String): com.keepsake.domain.timeline.TimelineEvent? =
        events.byId(id)?.let { row ->
            row.toTimeline(events.linksFor(listOf(id)).map { it.toSource() })
        }

    override suspend fun documents(): List<TimelineDocument> =
        events.documents().map { TimelineDocument(it.id, it.title, it.type) }

    private suspend fun snapshot(
        rows: List<TimelineRow>,
        query: TimelineQuery,
        window: DateWindow,
        zone: ZoneId,
    ): TimelineSnapshot {
        val links = if (rows.isEmpty()) emptyList() else events.linksFor(rows.map { it.event.id })
        val byEvent = links.groupBy { it.eventId }
        val aggregated = EventAggregator.aggregate(
            rows.map { row -> row.event.toTimeline(row.sources(byEvent[row.event.id].orEmpty())) },
            zone,
        )
        val ascending = query.window != TimelineWindow.PAST &&
            query.window != TimelineWindow.OVERDUE
        return TimelineSnapshot(
            window = window,
            events = aggregated,
            sections = TimelineGrouping.group(aggregated, zone, ascending),
            hasMore = rows.size >= query.limit,
        )
    }

    private fun offsetMillis(zone: ZoneId): Long =
        zone.rules.getOffset(clock.now()).totalSeconds * 1_000L

    private fun TimelineRow.sources(links: List<EventDocumentEntity>) = links
        .map { it.toSource() }
        .map { source -> source.copy(documentTitle = documentTitle, documentType = documentType) }
}

private fun Boolean.asInt(): Int = if (this) 1 else 0

data class TimelineDocumentRow(val id: String, val title: String, val type: String)
