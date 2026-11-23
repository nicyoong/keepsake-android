package com.keepsake.domain.timeline

/**
 * When reminders are wanted. Leads are calendar days before the event day, 0 meaning at
 * the scheduled time. A category decides the defaults, and an event may override its own
 * leads. Only deadline categories are enabled by default.
 */
data class ReminderPolicy(
    val leads: Map<EventCategory, Set<Int>> = DEFAULT_LEADS,
    val enabledCategories: Set<EventCategory> = DEFAULT_ENABLED,
    val reminderHour: Int = DEFAULT_HOUR,
) {
    init {
        require(reminderHour in 0..23) { "reminder hour must be a valid hour" }
        require(leads.values.flatten().all { it in 0..365 }) { "lead days must be 0 to 365" }
    }

    /** Event specific leads win over the category default. */
    fun leadsFor(event: TimelineEvent): Set<Int> =
        event.reminderLeadDays ?: leads[event.category].orEmpty()

    /**
     * A completed or dismissed event receives no new reminder. A low confidence machine
     * event is not reminded unless the user chose leads for it, so an uncertain date can
     * never silently become an authoritative deadline.
     */
    fun isEnabledFor(event: TimelineEvent): Boolean =
        event.category in enabledCategories && !event.isCompleted && !event.isDismissed &&
            (!event.needsReview || event.reminderLeadDays != null)

    fun withLeads(category: EventCategory, days: Set<Int>): ReminderPolicy =
        copy(leads = leads + (category to days))

    fun withEnabled(category: EventCategory, enabled: Boolean): ReminderPolicy =
        copy(enabledCategories = if (enabled) enabledCategories + category else enabledCategories - category)

    companion object {
        const val DEFAULT_HOUR = 9

        val DEFAULT_LEADS: Map<EventCategory, Set<Int>> = EventCategory.entries
            .filter { it.deadline }
            .associateWith { category ->
                if (category == EventCategory.APPOINTMENT) setOf(1, 0) else setOf(30, 14, 7, 1)
            }

        val DEFAULT_ENABLED: Set<EventCategory> = EventCategory.entries
            .filter { it.deadline }
            .toSet()
    }
}
