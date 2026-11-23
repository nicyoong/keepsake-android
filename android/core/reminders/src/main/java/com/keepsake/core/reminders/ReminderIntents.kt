package com.keepsake.core.reminders

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Opens the app from a notification with an immutable, explicit intent. The launch intent
 * belongs to this package, so no other app can receive it, and every request code is the
 * stable notification id.
 */
object ReminderIntents {
    const val EXTRA_EVENT_ID = "com.keepsake.app.extra.EVENT_ID"
    const val EXTRA_DOCUMENT_ID = "com.keepsake.app.extra.DOCUMENT_ID"

    fun forEvent(context: Context, eventId: String, requestCode: Int): PendingIntent? =
        launchIntent(context, EXTRA_EVENT_ID, eventId, requestCode)

    fun forDocument(context: Context, documentId: String, requestCode: Int): PendingIntent? =
        launchIntent(context, EXTRA_DOCUMENT_ID, documentId, requestCode)

    private fun launchIntent(
        context: Context,
        key: String,
        value: String,
        requestCode: Int,
    ): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        intent.putExtra(key, value)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
