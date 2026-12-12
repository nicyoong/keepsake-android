package com.keepsake.core.database

import androidx.room.Entity
import androidx.room.PrimaryKey

/** The local registration of this install. It is an identifier, never a credential. */
@Entity(tableName = "device_registrations")
data class DeviceRegistrationEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val name: String,
    val platform: String,
    val appVersion: String,
    val registeredAt: Long,
    val lastSyncAt: Long? = null,
    val active: Boolean = true,
)
