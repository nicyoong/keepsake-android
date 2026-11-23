package com.keepsake.domain.timeline

import java.time.Instant
import kotlinx.coroutines.flow.Flow

/** Why a scheduling attempt did not produce device work. */
enum class ScheduleOutcome { SCHEDULED, NOTIFICATIONS_DISABLED, FAILED }

/** Persisted reminders for events, including their delivery state. */
interface ReminderRepository {
    fun observeForEvent(eventId: String): Flow<List<Reminder>>

    suspend fun byId(id: String): Reminder?

    /** Enabled reminders that should exist on the device, soonest first. */
    suspend fun pending(now: Instant, limit: Int = PENDING_LIMIT): List<Reminder>

    /**
     * Makes the stored reminders equal [plans] for one event. A delivered reminder is
     * kept for history, an obsolete one is cancelled and a new one is inserted.
     */
    suspend fun replaceForEvent(eventId: String, plans: List<ReminderPlan>, at: Long): List<Reminder>

    suspend fun setEnabled(id: String, enabled: Boolean, at: Long): Boolean

    suspend fun markScheduled(ids: List<String>, at: Long): Int

    suspend fun markDelivered(id: String, at: Long): Boolean

    suspend fun markFailed(id: String, reason: String, at: Long): Boolean

    suspend fun cancel(id: String, at: Long): Boolean

    suspend fun cancelForEvent(eventId: String, at: Long): Int

    companion object {
        const val PENDING_LIMIT = 200
    }
}

/** User configuration of reminder leads, per category. */
interface ReminderPolicyRepository {
    fun observe(): Flow<ReminderPolicy>

    suspend fun current(): ReminderPolicy

    suspend fun save(policy: ReminderPolicy, at: Long): Boolean
}

/** The device side of reminders. Implementations must be idempotent per reminder id. */
interface ReminderScheduler {
    suspend fun schedule(reminder: Reminder): ScheduleOutcome

    suspend fun cancel(reminderId: String)

    suspend fun cancelEvent(eventId: String)

    /** True when durable work for this reminder is currently registered. */
    suspend fun isScheduled(reminderId: String): Boolean

    suspend fun notificationsAllowed(): Boolean
}
