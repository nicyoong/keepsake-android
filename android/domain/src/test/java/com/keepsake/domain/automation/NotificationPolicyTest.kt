package com.keepsake.domain.automation

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPolicyTest {
    private val preference = NotificationPreference(
        accountId = "acct-a", timezone = "UTC", quietStart = "22:00", quietEnd = "08:00", detailsEnabled = false,
    )

    @Test
    fun `quiet hours wrap across midnight and delay to the next allowed time`() {
        assertTrue(NotificationPolicy.isQuiet(preference, Instant.parse("2026-01-01T23:30:00Z")))
        assertTrue(NotificationPolicy.isQuiet(preference, Instant.parse("2026-01-01T03:00:00Z")))
        assertFalse(NotificationPolicy.isQuiet(preference, Instant.parse("2026-01-01T12:00:00Z")))
        assertEquals(
            Instant.parse("2026-01-02T08:00:00Z"),
            NotificationPolicy.nextAllowedTime(preference, Instant.parse("2026-01-01T23:30:00Z")),
        )
        assertEquals(Instant.parse("2026-01-01T12:00:00Z"), NotificationPolicy.nextAllowedTime(preference, Instant.parse("2026-01-01T12:00:00Z")))
    }

    @Test
    fun `preview hides details by default and duplicates are suppressed`() {
        val hidden = NotificationPolicy.format(preference, "Invoice due", "Policy A invoice 123")
        assertEquals("Keepsake reminder", hidden.title)
        assertEquals("You have an update to review.", hidden.body)
        assertEquals("Keepsake reminder", hidden.publicTitle)
        val shown = NotificationPolicy.format(preference.copy(detailsEnabled = true), "Invoice due", "Policy A invoice 123")
        assertEquals("Invoice due", shown.title)
        assertEquals("Keepsake reminder", shown.publicTitle)
        assertTrue(NotificationPolicy.suppressDuplicate(setOf("n1"), "n1"))
        assertFalse(NotificationPolicy.suppressDuplicate(setOf("n1"), "n2"))
    }
}
