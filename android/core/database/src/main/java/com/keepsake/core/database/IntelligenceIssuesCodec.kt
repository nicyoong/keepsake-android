package com.keepsake.core.database

import com.keepsake.domain.intelligence.ExtractionIssue
import com.keepsake.domain.intelligence.IssueSeverity
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.Json

internal fun List<ExtractionIssue>.toIssuesJson(): String = buildJsonArray {
    forEach { issue ->
        add(
            buildJsonObject {
                put("code", issue.code)
                put("severity", issue.severity.name)
                put("fieldName", issue.fieldName)
                put("message", issue.message)
            },
        )
    }
}.toString()

internal fun decodeIssues(json: String): List<ExtractionIssue> = runCatching {
    Json.parseToJsonElement(json).jsonArray.map { element ->
        val item = element.jsonObject
        ExtractionIssue(
            code = item["code"]?.jsonPrimitive?.content.orEmpty(),
            severity = IssueSeverity.entries.firstOrNull {
                it.name == item["severity"]?.jsonPrimitive?.content
            } ?: IssueSeverity.INFO,
            fieldName = item["fieldName"]?.jsonPrimitive?.contentOrNull,
            message = item["message"]?.jsonPrimitive?.content.orEmpty(),
        )
    }
}.getOrDefault(emptyList())
