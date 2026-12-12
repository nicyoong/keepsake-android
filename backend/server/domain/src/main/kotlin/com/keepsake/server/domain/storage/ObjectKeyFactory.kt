package com.keepsake.server.domain.storage

import java.util.UUID

/**
 * Generates account scoped object keys. The random suffix makes a key unguessable and
 * keeps one upload from colliding with another, while the prefix makes lifecycle rules
 * simple. A key is never derived from a filename or a client value.
 */
object ObjectKeyFactory {

    private val allowedKey = Regex("[A-Za-z0-9/_.-]{8,300}")

    fun key(ownerId: UUID, documentId: UUID, versionNumber: Int): String {
        val random = UUID.randomUUID().toString().replace("-", "")
        return "documents/${ownerId.serverPart()}/${documentId.serverPart()}/v$versionNumber-$random"
    }

    /** Upsert keys are used only for tests and never for a client supplied name. */
    fun validate(key: String): String {
        require(allowedKey.matches(key)) { "Invalid object key" }
        require(!key.contains("..") && !key.startsWith("/") && !key.contains("//")) {
            "Invalid object key"
        }
