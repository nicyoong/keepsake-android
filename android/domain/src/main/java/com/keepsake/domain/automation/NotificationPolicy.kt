package com.keepsake.domain.automation

import java.time.Instant
import java.time.ZoneId

/** Quiet hours, privacy-safe preview text and duplicate suppression decisions. */
object NotificationPolicy {
    private const val PRIVACY_TITLE = "Keepsake reminder"
    private const val PRIVACY_BODY = "You have an update to review."

    fun isQuiet(pref: NotificationPreference, instant: Instant): Boolean {
        val start = pref.quietStart?.let(NotificationPreference::parseTime) ?: return false
        val end = pref.quietEnd?.let(NotificationPreference::parseTime) ?: return false
        val time = instant.atZone(ZoneId.of(pref.timezone)).toLocalTime()
        return if (start <= end) !time.isBefore(start) && time.isBefore(end) else !time.isBefore(start) || time.isBefore(end)
    }

    fun nextAllowedTime(pref: NotificationPreference, instant: Instant): Instant {
        if (!isQuiet(pref, instant)) return instant
        val zone = ZoneId.of(pref.timezone)
        val end = NotificationPreference.parseTime(pref.quietEnd!!)!!
        val local = instant.atZone(zone)
        var candidate = local.withHour(end.hour).withMinute(end.minute).withSecond(0).withNano(0)
        if (!candidate.isAfter(local)) candidate = candidate.plusDays(1)
        return candidate.toInstant()
    }

    fun format(pref: NotificationPreference, title: String, body: String): NotificationText = NotificationText(
        title = if (pref.detailsEnabled) title else PRIVACY_TITLE,
        body = if (pref.detailsEnabled) body else PRIVACY_BODY,
        publicTitle = PRIVACY_TITLE, publicBody = PRIVACY_BODY,
    )

    fun suppressDuplicate(existingDedupeKeys: Set<String>, candidateKey: String): Boolean =
        candidateKey in existingDedupeKeys
}
