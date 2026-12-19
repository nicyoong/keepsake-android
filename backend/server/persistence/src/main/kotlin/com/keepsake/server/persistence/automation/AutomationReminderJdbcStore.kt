package com.keepsake.server.persistence.automation

import com.keepsake.server.domain.automation.NotificationRecord
import com.keepsake.server.domain.automation.ReminderRecord
import java.util.UUID
import kotlinx.serialization.encodeToString
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.JdbcTemplate
class AutomationReminderJdbcStore(private val jdbc: JdbcTemplate) {
    fun reminders(accountId: String): List<ReminderRecord> = jdbc.query(
        "SELECT reminder_json FROM automation_reminders WHERE owner_id = ? ORDER BY due_at, id",
        { rs, _ -> AutomationJson.decodeFromString<ReminderRecord>(rs.getString("reminder_json")) },
        UUID.fromString(accountId),
    )
    fun reminder(accountId: String, id: String): ReminderRecord? = jdbc.query(
        "SELECT reminder_json FROM automation_reminders WHERE owner_id = ? AND id = ?",
        { rs, _ -> AutomationJson.decodeFromString<ReminderRecord>(rs.getString("reminder_json")) },
        UUID.fromString(accountId), id,
    ).firstOrNull()
    fun saveReminder(reminder: ReminderRecord): ReminderRecord {
        val json = AutomationJson.encodeToString(reminder)
        val updated = jdbc.update(
            "UPDATE automation_reminders SET status = ?, due_at = ?, reminder_json = ? WHERE id = ? AND owner_id = ?",
            reminder.status.name, reminder.dueAt.ts(), json, reminder.id, UUID.fromString(reminder.accountId),
        )
        if (updated == 0) {
            jdbc.update(
                "INSERT INTO automation_reminders (id, owner_id, document_id, status, due_at, reminder_json) VALUES (?, ?, ?, ?, ?, ?)",
                reminder.id, UUID.fromString(reminder.accountId), reminder.documentId,
                reminder.status.name, reminder.dueAt.ts(), json,
            )
        }
        return reminder
    }
    fun notifications(accountId: String): List<NotificationRecord> = jdbc.query(
        "SELECT notification_json FROM automation_notifications WHERE owner_id = ? ORDER BY scheduled_at, id",
        { rs, _ -> AutomationJson.decodeFromString<NotificationRecord>(rs.getString("notification_json")) },
        UUID.fromString(accountId),
    )
    fun notify(accountId: String, id: String): NotificationRecord? = jdbc.query(
        "SELECT notification_json FROM automation_notifications WHERE owner_id = ? AND id = ?",
        { rs, _ -> AutomationJson.decodeFromString<NotificationRecord>(rs.getString("notification_json")) },
        UUID.fromString(accountId), id,
    ).firstOrNull()
    fun saveNotification(notification: NotificationRecord): NotificationRecord {
        val json = AutomationJson.encodeToString(notification)
        if (notify(notification.accountId, notification.id) != null) {
            jdbc.update(
                "UPDATE automation_notifications SET status = ?, scheduled_at = ?, notification_json = ? WHERE id = ? AND owner_id = ?",
                notification.status.name, notification.scheduledAt.ts(), json,
                notification.id, UUID.fromString(notification.accountId),
            )
        } else {
            try {
                jdbc.update(
                    "INSERT INTO automation_notifications (id, owner_id, status, scheduled_at, dedupe_key, notification_json) VALUES (?, ?, ?, ?, ?, ?)",
                    notification.id, UUID.fromString(notification.accountId), notification.status.name,
                    notification.scheduledAt.ts(), notification.dedupeKey, json,
                )
            } catch (_: DuplicateKeyException) {
                return jdbc.query("SELECT notification_json FROM automation_notifications WHERE owner_id = ? AND dedupe_key = ?",
                    { rs, _ -> AutomationJson.decodeFromString<NotificationRecord>(rs.getString("notification_json")) },
                    UUID.fromString(notification.accountId), notification.dedupeKey).firstOrNull() ?: notification
            }
        }
        return notification
    }
}
