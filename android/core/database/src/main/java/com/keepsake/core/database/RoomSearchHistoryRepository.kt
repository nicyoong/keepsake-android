package com.keepsake.core.database

import com.keepsake.core.common.Ulid
import com.keepsake.domain.search.SearchHistoryEntry
import com.keepsake.domain.search.SearchHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local search history. Recording is a transaction so replacing a repeated query
 * and trimming to the limit cannot leave a duplicate or an unbounded table.
 */
@Singleton
class RoomSearchHistoryRepository @Inject constructor(
    private val database: AppDatabase,
    private val dao: SearchHistoryDao,
) : SearchHistoryRepository {

    override fun observeRecent(): Flow<List<SearchHistoryEntry>> =
        dao.observeRecent(SearchHistoryRepository.LIMIT).map { rows ->
            rows.map { SearchHistoryEntry(it.id, it.query, it.createdAt) }
        }

    override suspend fun record(query: String, at: Long): Boolean {
        val display = query.trim()
        val normalized = display.lowercase()
        if (display.isEmpty()) return false
        database.writeTransaction {
            dao.deleteByNormalized(normalized)
            dao.upsert(SearchHistoryEntity(Ulid.new(), display, normalized, at))
            dao.trim(SearchHistoryRepository.LIMIT)
        }
        return true
    }

    override suspend fun delete(id: String): Boolean = dao.delete(id) > 0

    override suspend fun clear() = dao.clear()
}
