package com.keepsake.core.reminders

import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationNotificationsTest {
    @Test
    fun `notification preview hides details by default`() {
        assertEquals(
            "Keepsake reminder" to "You have an update to review.",
            AutomationNotifications.display(false, "Policy renewal", "Policy ends soon"),
        )
        assertEquals(
            "Policy renewal" to "Policy ends soon",
            AutomationNotifications.display(true, "Policy renewal", "Policy ends soon"),
        )
    }
}
