package com.keepsake.server.domain.automation

import java.time.Instant
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

class AutomationNotificationModelsTest {
    private val notification = NotificationRecord("n1", "acct-a", "Invoice due", "Invoice 123", "INVOICE", dedupeKey = "n1", createdAt = 1L, scheduledAt = 2L)

    @Test fun `delivery states follow dispatch then delivery`() {
        val dispatched = notification.dispatched(3L)
        assertThat(dispatched.attempts).isEqualTo(1)
        val delivered = dispatched.delivered(4L)
        assertThat(delivered.status).isEqualTo(NotificationStatus.DELIVERED)
        assertThat(delivered.markRead(5L).status).isEqualTo(NotificationStatus.READ)
        assertThat(delivered.dismiss(6L).status).isEqualTo(NotificationStatus.DISMISSED)
        assertThat(dispatched.failed("offline").status).isEqualTo(NotificationStatus.FAILED)
        assertThatThrownBy { notification.delivered(3L) }.isInstanceOf(IllegalArgumentException::class.java)
        assertThatThrownBy { notification.copy(dedupeKey = "") }.isInstanceOf(IllegalArgumentException::class.java)
    }

    @Test fun `quiet hours and previews protect sensitive text`() {
        val pref = NotificationPreference("acct-a", "UTC", "22:00", "08:00", false)
        assertThat(NotificationPolicy.isQuiet(pref, Instant.parse("2026-01-01T23:30:00Z"))).isTrue()
        assertThat(NotificationPolicy.isQuiet(pref, Instant.parse("2026-01-01T12:00:00Z"))).isFalse()
        assertThat(NotificationPolicy.preview(pref, "Invoice due", "Secret")).isEqualTo("Keepsake reminder" to "You have an update to review.")
        assertThat(NotificationPolicy.preview(pref.copy(detailsEnabled = true), "Invoice due", "Secret")).isEqualTo("Invoice due" to "Secret")
        assertThat(NotificationPolicy.isQuiet(NotificationPreference("acct-a", "UTC"), Instant.EPOCH)).isFalse()
    }
}
