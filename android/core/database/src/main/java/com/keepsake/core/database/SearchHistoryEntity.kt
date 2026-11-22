package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * One remembered query. [normalizedQuery] is unique so repeating a search moves
 * the existing entry to the front instead of adding a duplicate. History stores
 * the query text only and never a result, snippet or document reference.
 */
@Entity(
    tableName = "search_history",
    indices = [Index(value = ["normalizedQuery"], unique = true)],
)
data class SearchHistoryEntity(
    @PrimaryKey val id: String,
    val query: String,
    val normalizedQuery: String,
    val createdAt: Long,
)
