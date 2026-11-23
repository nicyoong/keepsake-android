package com.keepsake.core.reminders

/** Stable work names and tags, so one reminder maps to exactly one unit of device work. */
object ReminderWork {
    const val KEY_REMINDER_ID = "reminderId"
    const val MAINTENANCE_NAME = "keepsake.reminder.maintenance"
    const val REMINDER_TAG = "keepsake.reminder"

    fun uniqueName(reminderId: String): String = "keepsake.reminder.$reminderId"

    fun eventTag(eventId: String): String = "keepsake.reminder.event.$eventId"
}
