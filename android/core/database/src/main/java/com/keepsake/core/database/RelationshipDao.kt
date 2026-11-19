package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface RelationshipDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RelationshipEntity)

    @Query("SELECT * FROM relationships WHERE id = :id")
    suspend fun byId(id: String): RelationshipEntity?
}
