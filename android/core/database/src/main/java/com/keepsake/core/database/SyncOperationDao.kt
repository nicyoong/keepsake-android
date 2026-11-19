package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface SyncOperationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun enqueue(operation: SyncOperationEntity)

    @Query("SELECT * FROM sync_operations WHERE id = :id")
    suspend fun byId(id: String): SyncOperationEntity?
}
