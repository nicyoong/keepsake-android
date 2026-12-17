package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class AutomationNotificationTest {
    private val notification = AutomationNotification(
        id = "n1", accountId = "acct-a", title = "Invoice payment due", body = "Invoice 123",
        category = "INVOICE", dedupeKey = "n1", createdAt = 1_000L, scheduledAt = 2_000L,
    )

    @Test
    fun `delivery states follow dispatch then delivery`() {
        val dispatched = notification.dispatched(3_000L)
        assertEquals(NotificationStatus.DISPATCHED, dispatched.status)
        assertEquals(1, dispatched.attempts)
        val delivered = dispatched.delivered(4_000L)
        assertEquals(NotificationStatus.DELIVERED, delivered.status)
        assertEquals(NotificationStatus.READ, delivered.markRead(5_000L).status)
        assertEquals(NotificationStatus.DISMISSED, delivered.dismiss(5_000L).status)
        assertEquals(NotificationStatus.FAILED, dispatched.failed("offline", 4_000L).status)
        assertEquals(NotificationStatus.SUPPRESSED, notification.suppress().status)
    }

    @Test
    fun `invalid transitions and identity are rejected`() {
        assertThrows(IllegalArgumentException::class.java) { notification.delivered(3_000L) }
        assertThrows(IllegalArgumentException::class.java) { notification.markRead(3_000L) }
        assertThrows(IllegalArgumentException::class.java) { notification.dismiss(3_000L) }
        assertThrows(IllegalArgumentException::class.java) { notification.failed("offline", 3_000L).failed("again", 4_000L) }
        assertThrows(IllegalArgumentException::class.java) { notification.copy(dedupeKey = "") }
    }
}
