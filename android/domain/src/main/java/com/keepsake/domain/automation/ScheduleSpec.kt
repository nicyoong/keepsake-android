package com.keepsake.domain.automation

import kotlinx.serialization.Serializable

@Serializable
sealed interface ScheduleSpec {
    @Serializable data class OneTime(val atEpochMs: Long) : ScheduleSpec
    @Serializable data class RelativeToDueDate(
        val dueDate: String, val offsetDays: Int, val hour: Int = 9, val timezone: String = "UTC",
    ) : ScheduleSpec
    @Serializable data class CalendarDate(
        val date: String, val hour: Int = 9, val timezone: String = "UTC",
    ) : ScheduleSpec
    @Serializable data class Monthly(
        val startDate: String, val dayOfMonth: Int, val hour: Int = 9,
        val timezone: String = "UTC", val count: Int = 12,
    ) : ScheduleSpec
}

data class PlannedTrigger(
    val idempotencyKey: String,
    val atEpochMs: Long,
    val localDate: String,
    val offsetDays: Int? = null,
    val missed: Boolean = false,
)
