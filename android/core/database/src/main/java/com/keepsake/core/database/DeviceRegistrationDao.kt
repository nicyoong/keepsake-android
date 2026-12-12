package com.keepsake.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DeviceRegistrationDao {
    @Query("SELECT * FROM device_registrations WHERE active = 1 LIMIT 1")
    suspend fun active(): DeviceRegistrationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(device: DeviceRegistrationEntity)

    @Query("UPDATE device_registrations SET lastSyncAt = :at WHERE id = :id")
    suspend fun markSynced(id: String, at: Long): Int
}
