package com.keepsake.core.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.keepsake.domain.timeline.Reminder
import com.keepsake.domain.timeline.TimelineEvent
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts reminder notifications on one channel. The default text hides the event title and
 * the document name, the content intent opens the event and an action opens the source
 * document when one exists.
 */
@Singleton
class ReminderNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: NotificationPreferences,
) : ReminderNotifier {

    override fun canPost(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    override fun notify(reminder: Reminder, event: TimelineEvent): Boolean {
        ensureChannel()
        if (!canPost()) return false
        val notification = runCatching { build(reminder, event) }.getOrNull() ?: return false
        return runCatching {
            NotificationManagerCompat.from(context).notify(reminder.notificationId, notification)
        }.isSuccess
    }

    fun cancel(notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }

    private fun build(reminder: Reminder, event: TimelineEvent) =
        NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title(event))
            .setContentText(text(event))
            .setContentIntent(ReminderIntents.forEvent(context, event.id, reminder.notificationId))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setGroup(GROUP)
            .apply {
                val documentId = event.primarySource?.documentId
                if (documentId != null) {
                    addAction(
                        0,
                        ACTION_OPEN_DOCUMENT,
                        ReminderIntents.forDocument(
                            context,
                            documentId,
                            reminder.notificationId + DOCUMENT_ACTION_OFFSET,
                        ),
                    )
                }
            }
            .build()

    private fun title(event: TimelineEvent): String =
        if (preferences.showEventDetails()) event.title else DEFAULT_TITLE

    private fun text(event: TimelineEvent): String {
        if (!preferences.showEventDetails()) return DEFAULT_TEXT
        val date = event.dateIn(ZoneId.systemDefault())
            ?.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
        return listOfNotNull(event.category.label, date).joinToString(": ")
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = CHANNEL_DESCRIPTION },
        )
    }

    companion object {
        const val CHANNEL_ID = "keepsake.reminders"
        const val CHANNEL_NAME = "Reminders"
        const val CHANNEL_DESCRIPTION = "Deadlines and appointments from your documents"
        const val GROUP = "keepsake.reminders.group"
        const val DEFAULT_TITLE = "Keepsake reminder"
        const val DEFAULT_TEXT = "You have a reminder. Open Keepsake to review it."
        const val ACTION_OPEN_DOCUMENT = "Open document"
        private const val DOCUMENT_ACTION_OFFSET = 1_000_000
    }
}
