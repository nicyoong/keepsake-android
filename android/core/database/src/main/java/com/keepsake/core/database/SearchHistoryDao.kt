package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SearchHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: SearchHistoryEntity)

    @Query("DELETE FROM search_history WHERE normalizedQuery = :normalized")
    suspend fun deleteByNormalized(normalized: String)

    @Query(
        "SELECT id, query, createdAt FROM search_history " +
            "ORDER BY createdAt DESC, id DESC LIMIT :limit",
    )
    fun observeRecent(limit: Int): Flow<List<SearchHistoryRow>>

    @Query("DELETE FROM search_history WHERE id = :id")
    suspend fun delete(id: String): Int

    @Query("DELETE FROM search_history")
    suspend fun clear()

    @Query(
        "DELETE FROM search_history WHERE id NOT IN " +
            "(SELECT id FROM search_history ORDER BY createdAt DESC, id DESC LIMIT :limit)",
    )
    suspend fun trim(limit: Int)
}
