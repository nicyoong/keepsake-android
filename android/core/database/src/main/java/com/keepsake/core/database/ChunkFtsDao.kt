package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.TypeConverter

/**
 * FTS5 virtual table over chunk text. Room registers this as a virtual table.
 * The FTS table is named [FTS_TABLE].
 */
@Dao
interface ChunkFtsDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(row: ChunkFtsRow)

    @Query(
        """
        SELECT rowid FROM $FTS_TABLE WHERE $FTS_TABLE MATCH :query LIMIT :limit
        """
    )
    suspend fun matchIds(query: String, limit: Int = 50): List<Long>

    @Query("SELECT COUNT(*) FROM $FTS_TABLE")
    suspend fun count(): Long

    companion object {
        const val FTS_TABLE = "chunk_fts"
    }
}

/** Row in the FTS5 virtual table. */
class ChunkFtsRow(
    val rowid: Long,
    val chunkId: String,
    val text: String,
)
