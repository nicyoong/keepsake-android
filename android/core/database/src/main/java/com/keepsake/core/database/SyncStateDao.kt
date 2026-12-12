package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncStateDao {
    @Query("SELECT * FROM sync_state WHERE id = 1")
    fun observe(): Flow<SyncStateEntity?>

    @Query("SELECT * FROM sync_state WHERE id = 1")
    suspend fun get(): SyncStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: SyncStateEntity)

    @Query("UPDATE sync_state SET cursor = :cursor, lastSuccessAt = :at, state = :state, lastErrorCategory = NULL WHERE id = 1")
    suspend fun markSuccess(cursor: String, at: Long, state: String): Int

    @Query("UPDATE sync_state SET state = :state, lastErrorCategory = :category WHERE id = 1")
    suspend fun markState(state: String, category: String?): Int
}
