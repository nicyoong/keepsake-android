package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncConflictDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conflict: SyncConflictEntity)

    @Query("SELECT * FROM sync_conflicts WHERE status = 'OPEN' ORDER BY createdAt, id")
    fun observeOpen(): Flow<List<SyncConflictEntity>>

    @Query("SELECT * FROM sync_conflicts WHERE id = :id")
    suspend fun byId(id: String): SyncConflictEntity?

    @Query("SELECT COUNT(*) FROM sync_conflicts WHERE status = 'OPEN'")
    fun observeOpenCount(): Flow<Int>

    @Query("UPDATE sync_conflicts SET status = :status WHERE id = :id")
    suspend fun setStatus(id: String, status: String): Int
}
