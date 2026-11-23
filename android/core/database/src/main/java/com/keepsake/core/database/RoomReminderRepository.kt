package com.keepsake.core.database

import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderPlan
import com.keepsake.domain.timeline.ReminderRepository
import com.keepsake.domain.timeline.ReminderState
import com.keepsake.domain.timeline.ReminderType
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Stores reminders with their delivery state. Replacing an event's reminders cancels
 * obsolete rows instead of deleting them, keeps delivered rows for history and revives a
 * failed row when the same lead becomes valid again.
 */
@Singleton
class RoomReminderRepository @Inject constructor(
    private val dao: ReminderDao,
) : ReminderRepository {

    override fun observeForEvent(eventId: String): Flow<List<Reminder>> =
        dao.observeForEvent(eventId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun byId(id: String): Reminder? = dao.byId(id)?.toDomain()

    override suspend fun pending(now: Instant, limit: Int): List<Reminder> =
        dao.pending(now.minus(PENDING_LOOKBACK).toEpochMilli(), limit).map { it.toDomain() }

    override suspend fun replaceForEvent(
        eventId: String,
        plans: List<ReminderPlan>,
        at: Long,
    ): List<Reminder> {
        val existing = dao.forEvent(eventId).associateBy { it.id }
        val planned = plans.map { it.id }.toSet()
        existing.values
            .filter { it.state == ReminderState.SCHEDULED.name && it.id !in planned }
            .forEach { dao.cancel(it.id) }
        val writes = plans.mapNotNull { plan ->
            val old = existing[plan.id]
            when {
                old == null -> plan.toReminder(at).toEntity(at)
                old.state == ReminderState.DELIVERED.name -> null
                else -> plan.toReminder(old.createdAt).toEntity(at).copy(version = old.version + 1)
            }
        }
        if (writes.isNotEmpty()) dao.upsertAll(writes)
        return dao.forEvent(eventId).map { it.toDomain() }
    }

    override suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Boolean =
        dao.setEnabled(id, enabled, at) > 0

    override suspend fun markScheduled(ids: List<String>, at: Long): Int =
        dao.markScheduled(ids, at)

    override suspend fun markDelivered(id: String, at: Long): Boolean =
        dao.markDelivered(id, at) > 0

    override suspend fun markFailed(id: String, reason: String, at: Long): Boolean =
        dao.markFailed(id, reason) > 0

    override suspend fun cancel(id: String, at: Long): Boolean = dao.cancel(id) > 0

    override suspend fun cancelForEvent(eventId: String, at: Long): Int =
        dao.cancelForEvent(eventId)

    companion object {
        /** Old triggers beyond this lookback cannot usefully be rescheduled. */
        val PENDING_LOOKBACK: Duration = Duration.ofDays(30)
    }
}

internal fun ReminderEntity.toDomain() = Reminder(
    id = id,
    eventId = eventId,
    triggerAt = Instant.ofEpochMilli(triggerAt),
    type = ReminderType.entries.firstOrNull { it.name == type } ?: ReminderType.CUSTOM,
    enabled = enabled,
    state = ReminderState.entries.firstOrNull { it.name == state } ?: ReminderState.FAILED,
    notificationId = notificationId,
    createdAt = createdAt,
    lastScheduledAt = lastScheduledAt,
    deliveredAt = deliveredAt,
    failureReason = failureReason,
)

internal fun Reminder.toEntity(at: Long) = ReminderEntity(
    id = id,
    eventId = eventId,
    triggerAt = triggerAt.toEpochMilli(),
    type = type.name,
    enabled = enabled,
    state = state.name,
    notificationId = notificationId,
    createdAt = createdAt,
    lastScheduledAt = lastScheduledAt,
    deliveredAt = deliveredAt,
    failureReason = failureReason,
    updatedAt = at,
)
