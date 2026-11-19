package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

/**
 * A dated event extracted from a document. [eventDate] holds date only facts, while
 * [startAt] holds a precise UTC instant when the source states one.
 */
@Entity(
    tableName = "events",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.SET_NULL,
        ),
        ForeignKey(
            entity = EntityRecord::class,
            parentColumns = ["id"],
            childColumns = ["entityId"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["documentId"]),
        Index(value = ["entityId"]),
        Index(value = ["eventDate"]),
        Index(value = ["startAt"]),
    ],
)
data class EventEntity(
    @PrimaryKey val id: String,
    val documentId: String?,
    val entityId: String?,
    val title: String,
    val description: String?,
    val eventDate: LocalDate?,
    val startAt: Long?,
    val location: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val deletedAt: Long?,
    val syncStatus: String,
    val version: Long,
)
