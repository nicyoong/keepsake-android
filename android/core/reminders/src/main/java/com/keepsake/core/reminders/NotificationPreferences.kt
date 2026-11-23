package com.keepsake.core.reminders

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Notification visibility is off by default, so a lock screen never shows an event title
 * or a document name unless the user asks for it.
 */
@Singleton
class NotificationPreferences @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val preferences = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun showEventDetails(): Boolean = preferences.getBoolean(KEY_DETAILS, false)

    fun setShowEventDetails(show: Boolean) {
        preferences.edit().putBoolean(KEY_DETAILS, show).apply()
    }

    companion object {
        const val FILE = "keepsake_reminder_preferences"
        const val KEY_DETAILS = "show_event_details"
    }
}
