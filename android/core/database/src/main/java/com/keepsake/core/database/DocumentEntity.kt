package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** One stored source document. [name] is the file name; ids are client generated ULIDs. */
@Entity(
    tableName = "documents",
    indices = [Index(value = ["contentHash"]), Index(value = ["createdAt"])],
)
data class DocumentEntity(
    @PrimaryKey val id: String,
    val contentHash: String,
    val name: String,
    val type: String,
    val createdAt: Long,
)
