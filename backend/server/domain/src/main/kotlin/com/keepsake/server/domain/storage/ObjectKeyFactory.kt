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
        return key
    }

    /**
     * Removes path separators, control characters and leading dots. The extension is not
     * trusted for type detection; it is kept only for display and download naming.
     */
    fun sanitizeFilename(name: String): String {
        val base = name.substringAfterLast('/').substringAfterLast('\\')
        val clean = base.filter { !it.isISOControl() && it !in "<>:\"|?*" }
            .trim()
            .trimStart('.')
            .replace(Regex("\\s+"), " ")
        require(clean.isNotEmpty()) { "Filename must not be blank" }
        require(clean.length <= 200) { "Filename must be at most 200 characters" }
        require(clean != "." && clean != "..") { "Invalid filename" }
        return clean
    }

    private fun UUID.serverPart(): String = toString()
}
