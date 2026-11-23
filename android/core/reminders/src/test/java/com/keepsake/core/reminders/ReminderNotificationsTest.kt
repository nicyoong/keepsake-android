package com.keepsake.core.reminders

import android.app.Notification
import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.keepsake.domain.timeline.EventCategory
import com.keepsake.domain.timeline.EventTiming
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.ReminderType
import com.keepsake.domain.timeline.TimelineEvent
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReminderNotificationsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val preferences = NotificationPreferences(context)
    private val notifications = ReminderNotifications(context, preferences)
    private val manager = context.getSystemService(NotificationManager::class.java)

    @Before
    fun grantNotifications() {
        shadowOf(context as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    private val event = TimelineEvent(
        id = "e1",
        title = "Insurance renewal",
        description = null,
        category = EventCategory.POLICY_RENEWAL,
        timing = EventTiming.DateOnly(LocalDate.of(2026, 6, 1)),
        createdAt = 1L,
        updatedAt = 1L,
    )

    private val reminder = Reminder(
        id = "r1",
        eventId = "e1",
        triggerAt = Instant.parse("2026-06-01T07:00:00Z"),
        type = ReminderType.AT_TIME,
        notificationId = 42,
        createdAt = 1L,
    )

    @Test
    fun `a notification is posted on the reminders channel with generic text`() {
        assertTrue(notifications.notify(reminder, event))

        val posted = shadowOf(manager).allNotifications.last()
        assertNotNull(manager.getNotificationChannel(ReminderNotifications.CHANNEL_ID))
        assertEquals(ReminderNotifications.CHANNEL_ID, posted.channelId)
        assertEquals(ReminderNotifications.DEFAULT_TITLE, posted.extras.getString(Notification.EXTRA_TITLE))
        assertEquals(ReminderNotifications.DEFAULT_TEXT, posted.extras.getString(Notification.EXTRA_TEXT))
        assertEquals(ReminderNotifications.GROUP, posted.group)
    }

    @Test
    fun `details appear only when the user enabled them`() {
        preferences.setShowEventDetails(true)

        notifications.notify(reminder, event)

        val posted = shadowOf(manager).allNotifications.last()
        assertEquals("Insurance renewal", posted.extras.getString(Notification.EXTRA_TITLE))
        assertTrue(posted.extras.getString(Notification.EXTRA_TEXT)!!.contains("Policy renewal"))
    }

    @Test
    fun `no notification is posted when the user turned notifications off`() {
        shadowOf(manager).setNotificationsEnabled(false)

        assertFalse(notifications.canPost())
        assertFalse(notifications.notify(reminder, event))
        assertTrue(shadowOf(manager).allNotifications.isEmpty())
    }

    @Test
    fun `the same reminder replaces its notification instead of adding one`() {
        notifications.notify(reminder, event)
        notifications.notify(reminder, event)

        assertEquals(1, shadowOf(manager).allNotifications.size)
    }
}
