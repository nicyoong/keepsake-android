package com.keepsake.server.domain.sync

import com.keepsake.server.domain.documents.DocumentType
import com.keepsake.server.domain.entities.EntityKind

/** Rejects a malformed payload before any row or change record is written. */
object SyncPayloadValidator {

    fun validate(type: SyncResourceType, payload: Map<String, String?>): String? = when (type) {
        SyncResourceType.DOCUMENT -> document(payload)
        SyncResourceType.ENTITY -> entity(payload)
        else -> null
    }

    private fun document(payload: Map<String, String?>): String? {
        text(payload, "title", 300)?.let { return it }
        text(payload, "originalFilename", 255)?.let { return it }
        text(payload, "mimeType", 150)?.let { return it }
        if (payload["documentType"] !in DocumentType.entries.map { it.name }) {
            return "documentType is not valid"
        }
        payload["fileSize"]?.let { value ->
            if (value.toLongOrNull()?.let { it >= 0 } != true) return "fileSize must be zero or more"
        }
        return null
    }

    private fun entity(payload: Map<String, String?>): String? {
        if (payload["kind"] !in EntityKind.entries.map { it.name }) return "kind is not valid"
        text(payload, "canonicalName", 200)?.let { return it }
        payload["confidence"]?.let { value ->
            if (value.toFloatOrNull()?.let { it in 0f..1f } != true) return "confidence must be between 0 and 1"
        }
        return null
    }

    private fun text(payload: Map<String, String?>, field: String, max: Int): String? {
        val value = payload[field]?.trim()
        if (value.isNullOrEmpty()) return "$field is required"
        if (value.length > max) return "$field is too long"
        return null
    }
}
