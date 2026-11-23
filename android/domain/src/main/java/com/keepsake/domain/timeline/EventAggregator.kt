package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.ReviewStatus
import java.time.ZoneId

/**
 * Collapses rows that describe the same event. Rows merge only when category, local day,
 * local start time and normalized title all agree, so two unrelated events that share a
 * date stay separate and a conflicting date is never silently overwritten. Source
 * documents are unioned and a user reviewed row wins over a machine row.
 */
object EventAggregator {

    fun aggregate(events: List<TimelineEvent>, zone: ZoneId): List<TimelineEvent> =
        events.groupBy { key(it, zone) }
            .map { (_, group) -> merge(group) }
            .sortedWith(compareBy({ it.startInstant(zone) == null }, { it.startInstant(zone) }, { it.title }))

    fun key(event: TimelineEvent, zone: ZoneId): String {
        val date = event.timing.dateIn(zone)?.toString() ?: "undated"
        val time = (event.timing as? EventTiming.Timed)
            ?.start?.atZone(event.timing.zone ?: zone)?.toLocalTime()?.toString() ?: "all-day"
        return "${event.category.name}|$date|$time|${normalize(event.title)}"
    }

    /** Merges rows that already share one key. */
    fun merge(group: List<TimelineEvent>): TimelineEvent {
        require(group.isNotEmpty()) { "nothing to merge" }
        val preferred = group.firstOrNull { it.verification.isUserSet || it.userCreated } ?: group.first()
        val sources = group.flatMap { it.sources }
            .distinctBy { it.documentId to it.role }
        val verification = when {
            group.any { it.verification == ReviewStatus.REJECTED } -> ReviewStatus.REJECTED
            else -> preferred.verification
        }
        return preferred.copy(
            sources = sources,
            description = preferred.description ?: group.firstNotNullOfOrNull { it.description },
            confidence = group.map { it.confidence }.strongest(),
            verification = verification,
            reminderLeadDays = preferred.reminderLeadDays
                ?: group.firstNotNullOfOrNull { it.reminderLeadDays },
            completedAt = preferred.completedAt ?: group.firstNotNullOfOrNull { it.completedAt },
            createdAt = group.minOf { it.createdAt },
            updatedAt = group.maxOf { it.updatedAt },
        )
    }

    internal fun normalize(title: String): String =
        title.trim().lowercase().replace(Regex("\\s+"), " ").trimEnd('.', ',', ';', ':')
}

/** Keeps the strongest confidence when duplicates disagree. */
internal fun Iterable<Confidence>.strongest(): Confidence = minBy { it.ordinal }
