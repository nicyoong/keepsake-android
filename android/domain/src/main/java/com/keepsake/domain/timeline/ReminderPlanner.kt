package com.keepsake.domain.timeline

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Turns an event and the reminder policy into concrete triggers. Date only events fire at
 * the policy hour on the reminder day, never at midnight, and timed events fire at the
 * event's own time of day. Triggers already in the past are not planned, so a new
 * reminder is never created retroactively.
 */
object ReminderPlanner {

    fun plan(
        event: TimelineEvent,
        policy: ReminderPolicy,
        zone: ZoneId,
        now: Instant,
    ): List<ReminderPlan> {
        if (!policy.isEnabledFor(event)) return emptyList()
        if (event.startInstant(zone) == null) return emptyList()
        val eventZone = (event.timing as? EventTiming.Timed)?.zone ?: zone
        val day = event.dateIn(zone) ?: return emptyList()
        return policy.leadsFor(event)
            .sortedDescending()
            .mapNotNull { lead ->
                val trigger = when (val timing = event.timing) {
                    is EventTiming.DateOnly -> day.minusDays(lead.toLong())
                        .atTime(LocalTime.of(policy.reminderHour, 0))
                        .atZone(zone)
                        .toInstant()
                    is EventTiming.Timed -> timing.start.atZone(eventZone)
                        .minusDays(lead.toLong())
                        .toInstant()
                    is EventTiming.Uncertain -> return@mapNotNull null
                }
                if (!trigger.isAfter(now)) return@mapNotNull null
                ReminderPlan(
                    id = "${event.id}:reminder:$lead",
                    eventId = event.id,
                    triggerAt = trigger,
                    type = typeFor(lead),
                    leadDays = lead,
                )
            }
            .distinctBy { it.id }
            .sortedBy { it.triggerAt }
    }

    fun typeFor(leadDays: Int): ReminderType = when (leadDays) {
        30 -> ReminderType.LEAD_30_DAYS
        14 -> ReminderType.LEAD_14_DAYS
        7 -> ReminderType.LEAD_7_DAYS
        1 -> ReminderType.LEAD_1_DAY
        0 -> ReminderType.AT_TIME
        else -> ReminderType.CUSTOM
    }
}
