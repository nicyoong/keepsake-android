package com.keepsake.domain.search

import kotlinx.coroutines.flow.Flow

/** A remembered query. History is local, bounded and separate from the index. */
data class SearchHistoryEntry(val id: String, val query: String, val createdAt: Long)

interface SearchHistoryRepository {
    fun observeRecent(): Flow<List<SearchHistoryEntry>>

    /** Stores a query, replacing an existing identical entry. False when blank. */
    suspend fun record(query: String, at: Long): Boolean

    suspend fun delete(id: String): Boolean

    suspend fun clear()

    companion object {
        const val LIMIT = 20
    }
}
