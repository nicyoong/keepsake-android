package com.keepsake.server.domain.sync

import com.keepsake.server.common.BadRequestException
import com.keepsake.server.common.ForbiddenException
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class SyncCursorCodecTest {
    private val codec = SyncCursorCodec("test-cursor-secret")
    private val account = UUID.randomUUID()

    @Test
    fun `cursor round trips its sequence`() {
        val cursor = codec.encode(account, 42L)
        assertEquals(42L, codec.decode(cursor, account))
    }

    @Test
    fun `another account cannot read the cursor`() {
        val cursor = codec.encode(account, 1L)
        assertThrows(ForbiddenException::class.java) {
            codec.decode(cursor, UUID.randomUUID())
        }
        assertThrows(BadRequestException::class.java) { codec.decode("not-a-cursor", account) }
        assertThrows(BadRequestException::class.java) { codec.decode("a".repeat(513), account) }
    }

    @Test
    fun `a changed sequence is rejected`() {
        val cursor = codec.encode(account, 7L)
        val at = cursor.length / 2
        val replacement = if (cursor[at] == 'A') 'B' else 'A'
        val tampered = cursor.replaceRange(at, at + 1, replacement.toString())
        assertThrows(ForbiddenException::class.java) { codec.decode(tampered, account) }
    }

}
