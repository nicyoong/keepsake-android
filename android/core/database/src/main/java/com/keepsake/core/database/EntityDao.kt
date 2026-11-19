package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface EntityDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun upsert(entity: EntityRecord)

    @Query("SELECT * FROM entities WHERE id = :id")
    suspend fun byId(id: String): EntityRecord?
}
