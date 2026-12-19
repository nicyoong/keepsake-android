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
import com.keepsake.domain.automation.AutomationNotification
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Posts automation notifications on a private channel without document content. */
@Singleton
class AutomationNotifications @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: NotificationPreferences,
) {
    fun canPost(): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun notify(notification: AutomationNotification): Boolean {
        if (!canPost()) return false
        ensureChannel()
        val (title, body) = display(preferences.showEventDetails(), notification.title, notification.body)
        val built = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()
        return runCatching { NotificationManagerCompat.from(context).notify(notification.id.hashCode(), built) }.isSuccess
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
        const val CHANNEL_ID = "keepsake.automation"
        const val CHANNEL_NAME = "Automation"
        const val CHANNEL_DESCRIPTION = "Deadlines and reminders from your automation rules"

        fun display(showDetails: Boolean, title: String, body: String): Pair<String, String> =
            if (showDetails) title to body else "Keepsake reminder" to "You have an update to review."
    }
}
