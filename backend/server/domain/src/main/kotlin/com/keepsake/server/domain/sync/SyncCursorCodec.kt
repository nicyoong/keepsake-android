package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Opaque, account scoped cursor. The signature covers the account id and the last
 * applied sequence, so a client cannot move another account's feed or invent a future
 * position that skips changes. Cursors carry a key id and accept previous keys.
 */
class SyncCursorCodec(private val keyId: String, secret: String, previous: String = "") {
    constructor(secret: String) : this("1", secret, "")

    private val keys: Map<String, SecretKeySpec> = parseKeys(keyId, secret, previous)

    fun encode(accountId: UUID, sequence: Long): String {
        val body = "$PREFIX:$keyId:${accountId}:$sequence"
        val mac = sign(body, keys.getValue(keyId))
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString("$body:$mac".toByteArray(StandardCharsets.UTF_8))
    }

    fun decode(cursor: String, accountId: UUID): Long {
        if (cursor.length > MAX_CURSOR_LENGTH) throw invalid()
        val decoded = try {
            String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            throw invalid()
        }
        val parts = decoded.split(":")
        if (parts.size == 5 && parts[0] == PREFIX) {
            val key = keys[parts[1]] ?: throw ForbiddenException("SYNC_CURSOR_INVALID", "The cursor is not valid")
            val body = "${parts[0]}:${parts[1]}:${parts[2]}:${parts[3]}"
            if (!constantTimeEquals(sign(body, key), parts[4])) throw invalidSignature()
            if (parts[2] != accountId.toString()) throw scopeError()
            return parts[3].toLongOrNull()?.takeIf { it >= 0 } ?: throw invalid()
        }
        if (parts.size == 4 && parts[0] == LEGACY_PREFIX) {
            val body = "${parts[0]}:${parts[1]}:${parts[2]}"
            if (keys.values.none { constantTimeEquals(sign(body, it), parts[3]) }) throw invalidSignature()
            if (parts[1] != accountId.toString()) throw scopeError()
            return parts[2].toLongOrNull()?.takeIf { it >= 0 } ?: throw invalid()
        }
        throw invalid()
    }

    private fun sign(value: String, key: SecretKeySpec): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        return Base64.getUrlEncoder().withoutPadding()
            .encodeToString(mac.doFinal(value.toByteArray(StandardCharsets.UTF_8)))
    }

    private fun constantTimeEquals(first: String, second: String): Boolean {
        if (first.length != second.length) return false
        var result = 0
        first.indices.forEach { result = result or (first[it].code xor second[it].code) }
        return result == 0
    }

    private fun invalid(): BadRequestException =
        BadRequestException("SYNC_CURSOR_MALFORMED", "The cursor is malformed")

    private fun invalidSignature(): ForbiddenException =
        ForbiddenException("SYNC_CURSOR_INVALID", "The cursor is not valid")

    private fun scopeError(): ForbiddenException =
        ForbiddenException("SYNC_CURSOR_SCOPE", "The cursor belongs to another account")

    private companion object {
        const val PREFIX = "v2"
        const val LEGACY_PREFIX = "v1"
        const val MAX_CURSOR_LENGTH = 512

        fun key(secret: String): SecretKeySpec {
            require(secret.isNotBlank()) { "A sync cursor secret must not be blank" }
            return SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")
        }

        fun parseKeys(keyId: String, secret: String, previous: String): Map<String, SecretKeySpec> {
            require(keyId.isNotBlank()) { "The sync cursor key id must not be blank" }
            val keys = mutableMapOf(keyId to key(secret))
            previous.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { entry ->
                val id = entry.substringBefore(':', "").trim()
                val value = entry.substringAfter(':', "").trim()
                require(id.isNotEmpty() && value.isNotBlank()) { "Each previous cursor key must be id:secret" }
                require(id != keyId) { "The previous cursor key id must differ from the primary key id" }
                require(keys.put(id, key(value)) == null) { "Duplicate cursor key id" }
            }
            return keys
        }
    }
}
