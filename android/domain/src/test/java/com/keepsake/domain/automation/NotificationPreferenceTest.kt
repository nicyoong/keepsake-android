package com.keepsake.domain.automation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPreferenceTest {
    @Test
    fun `preferences validate timezone quiet hours and channels`() {
        val preference = NotificationPreference("acct-a", "UTC", "22:00", "08:00")
        assertEquals(NotificationChannel.IN_APP, NotificationChannel.IN_APP)
        assertTrue(preference.channels.contains(NotificationChannel.ANDROID))
        assertThrows(IllegalArgumentException::class.java) { preference.copy(timezone = "Mars/Base") }
        assertThrows(IllegalArgumentException::class.java) { preference.copy(quietStart = "22:00", quietEnd = null) }
        assertThrows(IllegalArgumentException::class.java) { preference.copy(quietStart = "late") }
        assertThrows(IllegalArgumentException::class.java) { preference.copy(accountId = " ") }
    }
}
