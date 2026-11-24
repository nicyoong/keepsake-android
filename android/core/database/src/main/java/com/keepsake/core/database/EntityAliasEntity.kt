package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One alternate name for an entity, kept after a merge so provenance survives. */
@Entity(
    tableName = "entity_aliases",
    foreignKeys = [
        ForeignKey(
            entity = EntityRecord::class,
            parentColumns = ["id"],
            childColumns = ["entityId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["entityId"]),
        Index(value = ["entityId", "normalizedAlias"], unique = true),
        Index(value = ["normalizedAlias"]),
    ],
)
data class EntityAliasEntity(
    @PrimaryKey val id: String,
    val entityId: String,
    val alias: String,
    val normalizedAlias: String,
    val source: String,
    val createdAt: Long,
)
