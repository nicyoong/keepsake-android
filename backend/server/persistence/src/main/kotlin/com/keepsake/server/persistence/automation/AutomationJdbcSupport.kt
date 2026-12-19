package com.keepsake.server.persistence.automation

import java.sql.Timestamp
import java.time.Instant
import kotlinx.serialization.json.Json

internal val AutomationJson = Json { ignoreUnknownKeys = true; encodeDefaults = true }

internal fun Instant.ts(): Timestamp = Timestamp.from(this)
internal fun Long.ts(): Timestamp = Timestamp.from(Instant.ofEpochMilli(this))
internal fun Timestamp.ms(): Long = toInstant().toEpochMilli()
