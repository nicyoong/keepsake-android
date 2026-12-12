package com.keepsake.feature.sync

import com.keepsake.core.database.AppDatabase
import com.keepsake.core.database.DocumentEntity
import com.keepsake.core.database.SyncConflictEntity
import com.keepsake.core.database.SyncOperationEntity
import com.keepsake.core.database.SyncStateEntity
import com.keepsake.core.database.inTransaction
import com.keepsake.core.network.ApiCaller
import com.keepsake.core.network.ApiResult
import com.keepsake.core.network.RegisterDeviceRequestDto
import com.keepsake.core.network.SyncChangeDto
import com.keepsake.core.network.SyncOperationDto
import com.keepsake.core.network.SyncPushRequestDto
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.coroutines.flow.first

/** The result of one engine run, safe to show in the UI. */
data class SyncResult(
    val state: String,
    val pendingOperations: Int,
    val openConflicts: Int,
    val lastSuccessAt: Long? = null,
)

/**
 * Drains the Room outbox, then applies server changes page by page. A page and its cursor
 * commit in one Room transaction, so an interrupted pull never skips a change.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val database: AppDatabase,
    private val remote: SyncRemote,
    private val caller: ApiCaller,
    private val json: Json,
) {

    suspend fun sync(now: Long = System.currentTimeMillis()): SyncResult {
        val states = database.syncStateDao()
        var state = states.get() ?: SyncStateEntity().also { states.upsert(it) }
        states.markState(SYNCING, null)

        if (state.deviceId == null) {
            state = registerDevice(state, now) ?: return result()
        }

        push(state.deviceId!!, now)?.let { return it }
        pull(now)?.let { return it }

        val conflicts = countConflicts()
        val finalState = if (conflicts > 0) CONFLICTS else UP_TO_DATE
        states.markState(finalState, null)
        return result()
    }

    private suspend fun registerDevice(state: SyncStateEntity, now: Long): SyncStateEntity? {
        val devices = database.deviceRegistrationDao()
        val existing = devices.active()
        if (existing != null) return state.copy(deviceId = existing.id)

        val id = UUID.randomUUID().toString()
        when (val response = caller.call {
            remote.registerDevice(
                RegisterDeviceRequestDto(id, "Android device", "android", "1.0"),
            )
        }) {
            is ApiResult.Success -> {
                devices.upsert(
                    com.keepsake.core.database.DeviceRegistrationEntity(
                        response.value.id, state.accountId.orEmpty(), response.value.name,
                        response.value.platform, response.value.appVersion, now,
                    ),
                )
                val updated = state.copy(deviceId = response.value.id, deviceName = response.value.name)
                database.syncStateDao().upsert(updated)
                return updated
            }
            is ApiResult.HttpError -> setFailure(statusFor(response.status), "device")
            is ApiResult.ConnectionError -> setFailure(OFFLINE, "network")
        }
        return null
    }

    private suspend fun push(deviceId: String, now: Long): SyncResult? {
        val outbox = database.syncOperationDao()
        val operations = outbox.nextBatch(MAX_BATCH)
        if (operations.isEmpty()) return null
        val request = SyncPushRequestDto(deviceId, operations = operations.map { it.toDto() })
        return when (val response = caller.call { remote.push(request) }) {
            is ApiResult.Success -> {
                database.inTransaction {
                    response.value.outcomes.forEach { outcome ->
                        val operation = operations.firstOrNull { it.id == outcome.operationId }
                            ?: return@forEach
                        when (outcome.status) {
                            "ACCEPTED", "ALREADY_APPLIED" -> {
                                outcome.resourceVersion?.let { version ->
                                    database.documentDao().markSynced(operation.entityId, version, now)
                                }
                                outbox.remove(operation.id)
                            }
                            "CONFLICT" -> {
                                val conflict = outcome.conflict
                                database.syncConflictDao().insert(
                                    SyncConflictEntity(
                                        id = UUID.randomUUID().toString(),
                                        resourceType = operation.entityType,
                                        resourceId = operation.entityId,
                                        localPayload = operation.payload ?: "{}",
                                        serverPayload = encode(conflict?.serverPayload.orEmpty()),
                                        baseVersion = conflict?.baseVersion ?: operation.baseServerVersion,
                                        serverVersion = conflict?.serverVersion ?: 0,
                                        changedFields = conflict?.changedFields.orEmpty().joinToString(","),
                                        createdAt = now,
                                    ),
                                )
                                outbox.remove(operation.id)
                            }
                            "VALIDATION_REJECTED", "UNAUTHORIZED" ->
                                outbox.failPermanently(operation.id, outcome.code ?: outcome.status, now)
                            else -> outbox.recordAttempt(operation.id, "FAILED", outcome.code, now)
                        }
                    }
                }
                null
            }
            is ApiResult.HttpError -> setFailure(statusFor(response.status), "push")
            is ApiResult.ConnectionError -> setFailure(OFFLINE, "network")
        }
    }

    private suspend fun pull(now: Long): SyncResult? {
        val states = database.syncStateDao()
        var cursor = states.get()?.cursor
        repeat(MAX_PAGES) {
            when (val response = caller.call { remote.pull(cursor, PAGE_SIZE) }) {
                is ApiResult.Success -> {
                    val page = response.value
                    database.inTransaction {
                        page.changes.forEach { applyChange(it, now) }
                    }
                    states.markSuccess(page.nextCursor, now, UP_TO_DATE)
                    cursor = page.nextCursor
                    if (!page.hasMore) return null
                }
                is ApiResult.HttpError -> return setFailure(statusFor(response.status), "pull")
                is ApiResult.ConnectionError -> return setFailure(OFFLINE, "network")
            }
        }
        return null
    }

    private suspend fun applyChange(change: SyncChangeDto, now: Long) {
        if (change.resourceType != "DOCUMENT") return
        val documents = database.documentDao()
        val existing = documents.bySyncId(change.resourceId)
        if (change.deleted) {
            if (existing != null && existing.deletedAt == null) {
                documents.upsert(
                    existing.copy(
                        deletedAt = now, updatedAt = now, syncStatus = SYNCED,
                        serverVersion = change.resourceVersion, version = existing.version + 1,
                    ),
                )
            }
            return
        }
        val payload = change.payload
        val title = payload["title"] ?: payload["originalFilename"] ?: "Untitled"
        val name = payload["originalFilename"] ?: title
        val type = payload["documentType"]?.takeIf { it in DOCUMENT_TYPES } ?: existing?.type ?: "TXT"
        val state = payload["processingStatus"]?.takeIf { it in PROCESSING_STATES }
            ?: existing?.state ?: "QUEUED"
        val createdAt = payload["creationDate"]?.let {
            runCatching { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
                .getOrNull()
        } ?: existing?.createdAt ?: now
        documents.upsert(
            existing?.copy(
                name = name, title = title, mimeType = payload["mimeType"] ?: existing.mimeType,
                type = type, state = state, createdAt = createdAt, updatedAt = now,
                deletedAt = null, syncStatus = SYNCED, serverVersion = change.resourceVersion,
                syncId = change.resourceId,
            ) ?: DocumentEntity(
                id = change.resourceId, contentHash = "", name = name, title = title,
                mimeType = payload["mimeType"] ?: "application/octet-stream",
                fileSize = payload["fileSize"]?.toLongOrNull() ?: 0L, storagePath = "",
                type = type, state = state, summary = null, checksum = null,
                createdAt = createdAt, updatedAt = now, deletedAt = null,
                syncStatus = SYNCED, version = 1, syncId = change.resourceId,
                serverVersion = change.resourceVersion,
            ),
        )
    }

    private suspend fun result(): SyncResult {
        val state = database.syncStateDao().get()
        val pending = database.syncOperationDao().countByStatus("PENDING") +
            database.syncOperationDao().countByStatus("FAILED")
        return SyncResult(
            state?.state ?: NEVER_SYNCED, pending, countConflicts(), state?.lastSuccessAt,
        )
    }

    private suspend fun countConflicts(): Int = database.syncConflictDao().observeOpenCount().first()

    private suspend fun setFailure(state: String, category: String): SyncResult {
        database.syncStateDao().markState(state, category)
        return result()
    }

    private fun statusFor(status: Int): String = if (status == 401 || status == 403) AUTH_REQUIRED else FAILED

    private fun SyncOperationEntity.toDto() = SyncOperationDto(
        operationId = id,
        resourceType = entityType,
        resourceId = syncId.ifBlank { entityId },
        operationType = operationType,
        baseVersion = baseServerVersion,
        payloadVersion = payloadVersion,
        payload = decode(payload),
    )

    private fun decode(payload: String?): Map<String, String?> {
        if (payload.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.parseToJsonElement(payload).jsonObject.mapValues { (_, value) ->
                (value as? JsonPrimitive)?.contentOrNull
            }
        }.getOrDefault(emptyMap())
    }

    private fun encode(payload: Map<String, String?>): String = JsonObject(
        payload.mapValues { (_, value) -> value?.let(::JsonPrimitive) ?: JsonNull },
    ).toString()

    companion object {
        const val SYNCING = "SYNCING"
        const val UP_TO_DATE = "UP_TO_DATE"
        const val NEVER_SYNCED = "NEVER_SYNCED"
        const val OFFLINE = "OFFLINE"
        const val FAILED = "FAILED"
        const val AUTH_REQUIRED = "AUTH_REQUIRED"
        const val CONFLICTS = "CONFLICTS"
        const val SYNCED = "SYNCED"
        private const val MAX_BATCH = 50
        private const val PAGE_SIZE = 50
        private const val MAX_PAGES = 20
        private val DOCUMENT_TYPES = setOf("PDF", "DOCX", "XLSX", "PPTX", "TXT", "MD", "CSV", "IMG")
        private val PROCESSING_STATES =
            setOf("QUEUED", "PARSING", "EXTRACTED", "EMBEDDED", "READY", "FAILED")
    }
}
