package com.keepsake.feature.sync

import com.keepsake.core.network.DeviceDto
import com.keepsake.core.network.KeepsakeApi
import com.keepsake.core.network.RegisterDeviceRequestDto
import com.keepsake.core.network.SyncPullResponseDto
import com.keepsake.core.network.SyncPushRequestDto
import com.keepsake.core.network.SyncPushResponseDto
import javax.inject.Inject
import javax.inject.Singleton

/** The narrow remote surface the engine needs, so tests can run without HTTP. */
interface SyncRemote {
    suspend fun push(request: SyncPushRequestDto): SyncPushResponseDto
    suspend fun pull(cursor: String?, limit: Int): SyncPullResponseDto
    suspend fun registerDevice(request: RegisterDeviceRequestDto): DeviceDto
}

@Singleton
class NetworkSyncRemote @Inject constructor(private val api: KeepsakeApi) : SyncRemote {
    override suspend fun push(request: SyncPushRequestDto) = api.push(request)
    override suspend fun pull(cursor: String?, limit: Int) = api.pull(cursor, limit)
    override suspend fun registerDevice(request: RegisterDeviceRequestDto) = api.registerDevice(request)
}
