package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One persisted reminder for one event. Trigger instants are UTC epoch milliseconds and
 * the state survives a process death, so the reminder can be reconciled with the work
 * the operating system actually holds.
 */
@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = EventEntity::class,
            parentColumns = ["id"],
            childColumns = ["eventId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["eventId"]),
        Index(value = ["state", "triggerAt"]),
    ],
)
data class ReminderEntity(
    @PrimaryKey val id: String,
    val eventId: String,
    val triggerAt: Long,
    val type: String,
    val enabled: Boolean,
    val state: String,
    val notificationId: Int,
    val createdAt: Long,
    val lastScheduledAt: Long?,
    val deliveredAt: Long?,
    val failureReason: String?,
    val updatedAt: Long,
    val version: Long = 1L,
)
