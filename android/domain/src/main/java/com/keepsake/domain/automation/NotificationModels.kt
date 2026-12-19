package com.keepsake.domain.automation

import kotlinx.serialization.Serializable
import java.time.LocalTime
import java.time.ZoneId

@Serializable
enum class NotificationPriority { LOW, DEFAULT, HIGH, URGENT }

@Serializable
enum class NotificationChannel { IN_APP, ANDROID, PUSH }

@Serializable
enum class NotificationStatus { SCHEDULED, DISPATCHED, DELIVERED, FAILED, SUPPRESSED, READ, DISMISSED }

@Serializable
data class NotificationPreference(
    val accountId: String, val timezone: String = "UTC",
    val quietStart: String? = null, val quietEnd: String? = null,
    val detailsEnabled: Boolean = false,
    val channels: Set<NotificationChannel> = setOf(NotificationChannel.IN_APP, NotificationChannel.ANDROID),
) {
    init {
        require(accountId.isNotBlank()) { "notification preference owner is required" }
        require(runCatching { ZoneId.of(timezone) }.isSuccess) { "notification timezone is invalid" }
        require((quietStart == null) == (quietEnd == null)) { "quiet hours need a start and an end" }
        if (quietStart != null && quietEnd != null) {
            require(parseTime(quietStart) != null && parseTime(quietEnd) != null) { "quiet hours must use HH:mm" }
        }
    }

    companion object {
        fun parseTime(value: String): LocalTime? = runCatching { LocalTime.parse(value) }.getOrNull()
    }
}

data class NotificationText(
    val title: String, val body: String, val publicTitle: String, val publicBody: String,
)
