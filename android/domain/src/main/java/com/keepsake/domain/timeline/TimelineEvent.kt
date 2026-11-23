package com.keepsake.domain.timeline

import com.keepsake.domain.intelligence.Confidence
import com.keepsake.domain.intelligence.Evidence
import com.keepsake.domain.intelligence.ReviewStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** How a source document relates to an event. */
enum class EventSourceRole { PRIMARY, RENEWAL_NOTICE, AMENDMENT, SUPPORTING }

/** One document that states this event, with the span of text that proves it. */
data class EventSource(
    val documentId: String,
    val role: EventSourceRole = EventSourceRole.PRIMARY,
    val evidence: Evidence? = null,
    val documentTitle: String? = null,
    val documentType: String? = null,
)

/**
 * An event as the timeline presents it. Several document rows can share one event, so
 * [sources] is a list rather than one document id. A user confirmed or edited event keeps
 * its fields through document reprocessing, and a dismissed event is hidden without
 * touching its source documents.
 */
data class TimelineEvent(
    val id: String,
    val title: String,
    val description: String?,
    val category: EventCategory,
    val timing: EventTiming,
    val sources: List<EventSource> = emptyList(),
    val confidence: Confidence = Confidence.UNVERIFIED,
    val verification: ReviewStatus = ReviewStatus.MACHINE,
    val userCreated: Boolean = false,
    val completedAt: Long? = null,
    val dismissedAt: Long? = null,
    val reminderLeadDays: Set<Int>? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    init {
        require(title.isNotBlank()) { "title must not be blank" }
        require(reminderLeadDays == null || reminderLeadDays.all { it in 0..365 }) {
            "lead days must be between 0 and 365"
        }
    }

    val isCompleted: Boolean get() = completedAt != null

    val isDismissed: Boolean get() = dismissedAt != null

    /** A deadline the user still has to act on. */
    val isOpenDeadline: Boolean get() = category.deadline && !isCompleted && !isDismissed

    /**
     * Low confidence machine values must be reviewed before they count as facts. A user
     * decision always clears the flag.
     */
    val needsReview: Boolean
        get() = !userCreated && verification == ReviewStatus.MACHINE &&
            confidence in setOf(Confidence.LOW, Confidence.UNVERIFIED)

    /** The document that best supports this event, preferring a primary source. */
    val primarySource: EventSource?
        get() = sources.firstOrNull { it.role == EventSourceRole.PRIMARY } ?: sources.firstOrNull()

    val documentIds: List<String> get() = sources.map { it.documentId }.distinct()

    fun dateIn(zone: ZoneId): LocalDate? = timing.dateIn(zone)

    fun startInstant(zone: ZoneId): Instant? = timing.startInstant(zone)

    /** Local copy with a user decision recorded. */
    fun reviewed(status: ReviewStatus, at: Long): TimelineEvent = copy(
        verification = status,
        updatedAt = at,
    )
}
