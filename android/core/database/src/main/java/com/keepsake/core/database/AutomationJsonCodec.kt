package com.keepsake.core.database

import kotlinx.serialization.json.Json

internal val AutomationDbJson = Json { ignoreUnknownKeys = true; encodeDefaults = true; classDiscriminator = "type" }

internal inline fun <reified T> decodeJson(row: AutomationRecordEntity): T = AutomationDbJson.decodeFromString(row.payloadJson)
