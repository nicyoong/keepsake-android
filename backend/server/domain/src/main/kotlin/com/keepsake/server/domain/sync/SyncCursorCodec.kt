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
 * position that skips changes.
 */
class SyncCursorCodec(secret: String) {
    private val key = SecretKeySpec(secret.toByteArray(StandardCharsets.UTF_8), "HmacSHA256")

    fun encode(accountId: UUID, sequence: Long): String {
        val body = "$PREFIX:${accountId}:$sequence"
        val mac = sign(body)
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
        if (parts.size != 4 || parts[0] != PREFIX) throw invalid()
        val body = "${parts[0]}:${parts[1]}:${parts[2]}"
        val expected = sign(body)
        if (!constantTimeEquals(expected, parts[3])) throw ForbiddenException("SYNC_CURSOR_INVALID", "The cursor is not valid")
        if (parts[1] != accountId.toString()) {
            throw ForbiddenException("SYNC_CURSOR_SCOPE", "The cursor belongs to another account")
        }
        return parts[2].toLongOrNull()?.takeIf { it >= 0 } ?: throw invalid()
    }

    private fun sign(value: String): String {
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

    private companion object {
        const val PREFIX = "v1"
        const val MAX_CURSOR_LENGTH = 512
    }
}
